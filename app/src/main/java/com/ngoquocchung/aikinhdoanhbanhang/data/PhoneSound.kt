package com.ngoquocchung.aikinhdoanhbanhang.data

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.os.Build
import android.os.SystemClock
import com.ngoquocchung.aikinhdoanhbanhang.core.Live
import com.ngoquocchung.aikinhdoanhbanhang.core.Sound
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Micro và loa của điện thoại, chạy ở chế độ cuộc gọi để máy tự khử tiếng vọng từ loa ngoài. Không ghi âm vào tệp. */
class PhoneSound(context: Context) : Sound {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val waiting = LinkedBlockingQueue<ByteArray>()
    private val lock = Any()
    private var rec: AudioRecord? = null; private var track: AudioTrack? = null; private var echo: AcousticEchoCanceler? = null; private var focus: AudioFocusRequest? = null
    @Volatile private var on = false
    /** Đổi số mỗi lần ngừng nói, để luồng phát bỏ mẩu tiếng đang cầm dở. */
    @Volatile private var turn = 0
    @Volatile private var busy = false
    private var written = 0L; private var wroteAt = 0L

    override val playing: Boolean get() = on && (busy || waiting.isNotEmpty() || synchronized(lock) {
        val t = track; t != null && written > (t.playbackHeadPosition.toLong() and 0xffffffffL) && SystemClock.elapsedRealtime() - wroteAt < 1_500
    })

    // Màn hình đã xin quyền micro trước khi gọi tới đây; thiếu quyền thì vẫn chỉ trả về false.
    @SuppressLint("MissingPermission")
    override fun start(onMic: (ByteArray) -> Unit, onLost: () -> Unit): Boolean {
        stop()
        val voice = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
        val ask = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(voice).setOnAudioFocusChangeListener { if (it == AudioManager.AUDIOFOCUS_LOSS || it == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) onLost() }.build()
        val ok = runCatching {
            focus = ask; audio.requestAudioFocus(ask)
            audio.mode = AudioManager.MODE_IN_COMMUNICATION; route()
            val inMin = AudioRecord.getMinBufferSize(Live.MIC_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val r = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, Live.MIC_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(inMin, 6_400)).also { rec = it }
            check(r.state == AudioRecord.STATE_INITIALIZED)
            if (AcousticEchoCanceler.isAvailable()) echo = AcousticEchoCanceler.create(r.audioSessionId)?.apply { enabled = true }
            val outMin = AudioTrack.getMinBufferSize(Live.VOICE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val t = AudioTrack.Builder().setAudioAttributes(voice).setSessionId(r.audioSessionId).setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(maxOf(outMin, 9_600))
                .setAudioFormat(AudioFormat.Builder().setSampleRate(Live.VOICE_RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()).build().also { track = it }
            check(t.state == AudioTrack.STATE_INITIALIZED)
            if (Build.VERSION.SDK_INT >= 31) t.setStartThresholdInFrames(Live.VOICE_RATE / 20)
            t.play(); r.startRecording(); check(r.recordingState == AudioRecord.RECORDSTATE_RECORDING)
            on = true
            thread(name = "tro-ly-nghe") { listen(r, onMic) }
            thread(name = "tro-ly-noi") { speak(t) }
        }.isSuccess
        if (!ok) { on = true; stop() }
        return ok
    }

    /** Có tai nghe thì dùng tai nghe, không thì mở loa ngoài. */
    @Suppress("DEPRECATION")
    private fun route() {
        if (Build.VERSION.SDK_INT >= 31) {
            val all = audio.availableCommunicationDevices
            val ear = setOf(AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET)
            (all.firstOrNull { it.type in ear } ?: all.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER })?.let { audio.setCommunicationDevice(it) }
        } else audio.isSpeakerphoneOn = !audio.isWiredHeadsetOn
    }

    private fun listen(r: AudioRecord, onMic: (ByteArray) -> Unit) {
        // Mỗi mẩu 40 mili giây, đúng cỡ Google khuyên.
        val buf = ByteArray(Live.MIC_RATE / 25 * 2)
        while (on && rec === r) { val n = runCatching { r.read(buf, 0, buf.size) }.getOrDefault(-1); if (n > 0) onMic(buf.copyOf(n)) else if (n < 0) break }
        runCatching { r.stop() }; r.release()
    }

    private fun speak(t: AudioTrack) {
        while (on && track === t) {
            val mine = turn
            val pcm = waiting.poll(100, TimeUnit.MILLISECONDS) ?: continue
            busy = true; var at = 0
            while (on && track === t && mine == turn && at < pcm.size) {
                val n = synchronized(lock) { if (mine != turn) 0 else t.write(pcm, at, minOf(pcm.size - at, 4_800), AudioTrack.WRITE_NON_BLOCKING).also { if (it > 0) { written += it / 2; wroteAt = SystemClock.elapsedRealtime() } } }
                if (n < 0) break
                at += n; if (n == 0) Thread.sleep(10)
            }
            busy = false
        }
        runCatching { t.stop() }; t.release()
    }

    override fun play(pcm: ByteArray) { if (on) waiting.add(pcm) }
    override fun hush() = synchronized(lock) { turn++; waiting.clear(); written = 0; track?.let { t -> runCatching { t.pause(); t.flush(); t.play() } }; Unit }

    override fun stop() {
        if (!on) return
        on = false
        synchronized(lock) { turn++; waiting.clear(); written = 0; busy = false }
        // Luồng nghe và luồng nói tự trả micro, loa khi thấy đã tắt; chưa kịp chạy thì trả ở đây.
        val r = rec; val t = track; rec = null; track = null
        if (r != null && r.recordingState != AudioRecord.RECORDSTATE_RECORDING) r.release()
        if (t != null && t.playState != AudioTrack.PLAYSTATE_PLAYING) t.release()
        runCatching { echo?.release() }; echo = null
        if (Build.VERSION.SDK_INT >= 31) audio.clearCommunicationDevice() else @Suppress("DEPRECATION") run { audio.isSpeakerphoneOn = false }
        audio.mode = AudioManager.MODE_NORMAL
        focus?.let { audio.abandonAudioFocusRequest(it) }; focus = null
    }
}
