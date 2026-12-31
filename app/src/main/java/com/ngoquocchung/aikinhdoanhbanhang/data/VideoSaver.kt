package com.ngoquocchung.aikinhdoanhbanhang.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.File

/** Ảnh người dùng chọn, đã thu nhỏ để gửi nhanh. */
class Photo(val bitmap: Bitmap, val jpeg: ByteArray)

object Media {
    private const val EDGE = 1280

    fun photo(c: Context, uri: Uri): Photo {
        val raw = if (Build.VERSION.SDK_INT >= 28) ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.contentResolver, uri)) { d, info, _ ->
            val big = maxOf(info.size.width, info.size.height)
            if (big > EDGE) d.setTargetSize(maxOf(1, info.size.width * EDGE / big), maxOf(1, info.size.height * EDGE / big))
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        } else {
            val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, size) }
            var step = 1; while (maxOf(size.outWidth, size.outHeight) / (step * 2) >= EDGE) step *= 2
            checkNotNull(c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = step }) })
        }
        // Ảnh đã tách nền: lót trắng, nếu không JPEG sẽ thành nền đen.
        val flat = Bitmap.createBitmap(raw.width, raw.height, Bitmap.Config.ARGB_8888)
        Canvas(flat).run { drawColor(Color.WHITE); drawBitmap(raw, 0f, 0f, null) }
        return Photo(flat, ByteArrayOutputStream().also { flat.compress(Bitmap.CompressFormat.JPEG, 88, it) }.toByteArray())
    }

    /** Lưu vào thư viện của máy, thư mục Movies/AI Kinh Doanh. */
    fun saveVideo(c: Context, file: File): Uri {
        val v = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "video-${System.currentTimeMillis()}.mp4"); put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= 29) { put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AI Kinh Doanh"); put(MediaStore.Video.Media.IS_PENDING, 1) }
        }
        val uri = checkNotNull(c.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, v))
        try {
            checkNotNull(c.contentResolver.openOutputStream(uri)).use { out -> file.inputStream().use { it.copyTo(out) } }
            if (Build.VERSION.SDK_INT >= 29) c.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) { c.contentResolver.delete(uri, null, null); throw e }
        return uri
    }
}

/** Nhớ video đang tạo dở để mở lại app vẫn lấy về được, vì Google đã tính tiền cho video đó. */
class PendingVideo(c: Context) {
    private val box = c.getSharedPreferences("video_cho", Context.MODE_PRIVATE)
    var id: String?
        get() = box.getString("id", null)
        set(v) { box.edit().apply { if (v == null) remove("id") else putString("id", v) }.apply() }
}
