package com.ngoquocchung.aikinhdoanhbanhang.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.ngoquocchung.aikinhdoanhbanhang.core.AdRules
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Mã bốn loại quảng cáo. Loại nào để trống thì loại đó tắt. */
data class AdUnits(val full: String, val reward: String, val banner: String, val open: String) {
    val any: Boolean get() = listOf(full, reward, banner, open).any { it.isNotBlank() }
}

/** Quảng cáo cho người dùng miễn phí. Nơi gọi phải tự chặn người dùng PRO; lịch hiện nằm ở [AdRules]. */
class AdsManager(context: Context, val units: AdUnits) {
    private val app = context.applicationContext
    private val memory = app.getSharedPreferences("quang_cao", Context.MODE_PRIVATE)
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(app)
    private var asked = false
    private var started = false
    private var leftAt = 0L
    /** Đang có quảng cáo che màn hình. Lúc đó rời hay quay lại không tính là rời app. */
    private var showing = false

    private val _ready = MutableStateFlow(false)
    /** Người dùng đã trả lời phần đồng ý và SDK đã chạy, được phép tải quảng cáo. */
    val ready: StateFlow<Boolean> = _ready
    val enabled: Boolean = units.any
    val privacyOptionsNeeded: Boolean
        get() = enabled && consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    private var lastFull: Long
        get() = memory.getLong("lan_cuoi", 0)
        set(v) = memory.edit().putLong("lan_cuoi", v).apply()
    private var launches: Int
        get() = memory.getInt("so_lan_mo", 0)
        set(v) = memory.edit().putInt("so_lan_mo", v).apply()
    private var results: Int
        get() = memory.getInt("so_ket_qua", 0)
        set(v) = memory.edit().putInt("so_ket_qua", v).apply()

    /** Một chỗ giữ sẵn quảng cáo đã tải, tự bỏ khi quá hạn. */
    private inner class Slot<A : Any>(private val unit: String, private val keep: Long, private val fetch: (String, (A?) -> Unit) -> Unit) {
        val state = MutableStateFlow<A?>(null)
        private var at = 0L; private var busy = false
        /** Tăng mỗi lần tải xong, kể cả hỏng, để nơi đang chờ biết mà thôi. */
        val done = MutableStateFlow(0)
        fun load() {
            if (unit.isBlank() || !_ready.value || busy || peek() != null) return
            busy = true
            fetch(unit) { busy = false; at = System.currentTimeMillis(); state.value = it; done.value++ }
        }
        fun peek(): A? { if (state.value != null && !AdRules.fresh(System.currentTimeMillis(), at, keep)) state.value = null; return state.value }
        fun take(): A? = peek().also { state.value = null }
    }

    private val full = Slot<InterstitialAd>(units.full, AdRules.KEEP) { id, got ->
        InterstitialAd.load(app, id, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) = got(ad)
            override fun onAdFailedToLoad(error: LoadAdError) = got(null)
        })
    }
    private val reward = Slot<RewardedAd>(units.reward, AdRules.KEEP) { id, got ->
        RewardedAd.load(app, id, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) = got(ad)
            override fun onAdFailedToLoad(error: LoadAdError) = got(null)
        })
    }
    private val open = Slot<AppOpenAd>(units.open, AdRules.KEEP_OPEN) { id, got ->
        AppOpenAd.load(app, id, AdRequest.Builder().build(), object : AppOpenAd.AppOpenAdLoadCallback() {
            override fun onAdLoaded(ad: AppOpenAd) = got(ad)
            override fun onAdFailedToLoad(error: LoadAdError) = got(null)
        })
    }

    /** Hỏi phần đồng ý nếu luật nơi người dùng ở yêu cầu, rồi tải sẵn quảng cáo. Gọi nhiều lần cũng được. */
    fun prepare(activity: Activity) {
        if (!enabled) return
        if (_ready.value) { loadAll(); return }
        if (asked) return
        asked = true
        consent.requestConsentInfoUpdate(
            activity, ConsentRequestParameters.Builder().build(),
            { UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { begin() } },
            // Mất mạng thì lần sau hỏi lại.
            { asked = false; begin() },
        )
        // Lần trước đã trả lời rồi thì không phải đợi mạng.
        begin()
    }
    private fun begin() {
        if (started || !consent.canRequestAds()) return
        started = true
        MobileAds.initialize(app) { }
        _ready.value = true
        loadAll()
    }
    /** Đang chờ quảng cáo mở app thì để nó tải một mình cho nhanh. */
    private var opening = false
    private fun loadAll() { open.load(); if (!opening) { full.load(); reward.load() } }
    fun showPrivacyOptions(activity: Activity) = UserMessagingPlatform.showPrivacyOptionsForm(activity) { begin() }

    private fun screen(after: () -> Unit) = object : FullScreenContentCallback() {
        private var over = false
        private fun end() { if (!over) { over = true; showing = false; loadAll(); after() } }
        override fun onAdShowedFullScreenContent() { lastFull = System.currentTimeMillis() }
        override fun onAdDismissedFullScreenContent() { lastFull = System.currentTimeMillis(); end() }
        override fun onAdFailedToShowFullScreenContent(error: AdError) = end()
    }

    /** Người dùng rời màn hình kết quả. */
    fun afterResult(activity: Activity, allowed: Boolean, next: () -> Unit) {
        if (!enabled || !allowed || showing) { next(); return }
        results++
        val ad = if (AdRules.afterResult(System.currentTimeMillis(), lastFull, results)) full.take() else null
        if (ad == null) { full.load(); next(); return }
        showing = true
        ad.fullScreenContentCallback = screen(next); ad.show(activity)
    }

    // ---- Xem quảng cáo để dùng một kiểu PRO một lần ----
    private val today: Long get() = LocalDate.now().toEpochDay()
    private val watched: Int get() = memory.getInt("so_thuong", 0)
    val canReward: Boolean get() = units.reward.isNotBlank() && AdRules.canReward(today, memory.getLong("ngay_thuong", 0), watched)

    /** Chờ có quảng cáo, tối đa [wait]. Trả về false nếu lúc này không có. */
    suspend fun awaitReward(wait: Long = 10_000): Boolean {
        if (reward.peek() != null) return true
        return withTimeoutOrNull(wait) {
            _ready.first { it }
            val n = reward.done.value
            reward.load()
            reward.done.first { it > n || reward.peek() != null }
            reward.peek() != null
        } == true
    }
    /** [done] nhận true khi người dùng xem đủ và được thưởng. */
    fun showReward(activity: Activity, done: (Boolean) -> Unit) {
        val ad = if (showing) null else reward.take()
        if (ad == null) { done(false); return }
        var earned = false
        showing = true
        ad.fullScreenContentCallback = screen { done(earned) }
        ad.show(activity) {
            earned = true
            val n = if (memory.getLong("ngay_thuong", 0) == today) watched + 1 else 1
            memory.edit().putLong("ngay_thuong", today).putInt("so_thuong", n).apply()
        }
    }

    // ---- Quảng cáo khi mở app ----
    /** Đếm một lần mở app. Trả về true nếu lần này nên chờ quảng cáo mở app. */
    fun launched(): Boolean {
        if (units.open.isBlank()) return false
        launches++
        return AdRules.onLaunch(System.currentTimeMillis(), lastFull, launches)
    }
    /** Chờ quảng cáo mở app lúc màn hình chờ còn đó, tối đa [wait], rồi hiện. Không kịp thì thôi, để lần sau. */
    suspend fun openFirst(activity: Activity, visible: () -> Boolean, wait: Long = 5_000) {
        opening = true; prepare(activity)
        val got = withTimeoutOrNull(wait) {
            _ready.first { it }
            if (open.peek() == null) { val n = open.done.value; open.load(); open.done.first { it > n || open.peek() != null } }
            open.peek()
        }
        opening = false; loadAll()
        if (got == null || !visible()) return
        var over = false
        showOpen(activity) { over = true }
        while (!over) delay(50)
    }
    private fun showOpen(activity: Activity, next: () -> Unit) {
        val ad = if (showing) null else open.take()
        if (ad == null) { next(); return }
        showing = true
        ad.fullScreenContentCallback = screen(next); ad.show(activity)
    }
    fun left() { if (!showing) leftAt = System.currentTimeMillis() }
    /** [allowed] là false khi người dùng có PRO, đang nói với trợ lý, hoặc đang dở việc không nên ngắt. */
    fun returned(activity: Activity, allowed: Boolean) {
        if (showing) return
        val since = leftAt; leftAt = 0
        if (enabled && allowed && AdRules.onReturn(System.currentTimeMillis(), since, lastFull, launches)) showOpen(activity) { }
    }
}
