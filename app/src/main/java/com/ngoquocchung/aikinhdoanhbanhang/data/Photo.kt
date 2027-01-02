package com.ngoquocchung.aikinhdoanhbanhang.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File

/** Ảnh người dùng chọn, đã thu nhỏ để gửi nhanh. [name] là tệp giữ tạm để dựng lại khi app bị tắt nền; trống là không giữ được. */
class Photo(val bitmap: Bitmap, val jpeg: ByteArray, val name: String = "") {
    /** Bản nhẹ để Gemini nhìn: vẫn đủ thấy chữ và logo, tải lên nhanh hơn trên mạng di động. */
    val light: ByteArray by lazy {
        val big = maxOf(bitmap.width, bitmap.height)
        if (big <= 1024) jpeg else {
            val s = Bitmap.createScaledBitmap(bitmap, maxOf(1, bitmap.width * 1024 / big), maxOf(1, bitmap.height * 1024 / big), true)
            ByteArrayOutputStream().also { s.compress(Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray().takeIf { it.size < jpeg.size } ?: jpeg
        }
    }
}

/** Ảnh của việc đang làm dở, nằm trong vùng riêng của app và không vào bản sao lưu. */
class PhotoStore(context: Context) {
    private val dir = File(context.noBackupFilesDir, "dang-lam")

    fun keep(p: Photo): Photo = runCatching {
        dir.mkdirs(); val name = "${System.nanoTime()}.jpg"
        File(dir, name).writeBytes(p.jpeg); Photo(p.bitmap, p.jpeg, name)
    }.getOrDefault(p)
    fun load(name: String): Photo? = runCatching {
        val b = File(dir, name).readBytes(); Photo(BitmapFactory.decodeByteArray(b, 0, b.size)!!, b, name)
    }.getOrNull()
    /** Xóa mọi ảnh không còn dùng. */
    fun clean(used: Set<String>) { dir.listFiles()?.filter { it.name !in used }?.forEach { it.delete() } }
}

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
}
