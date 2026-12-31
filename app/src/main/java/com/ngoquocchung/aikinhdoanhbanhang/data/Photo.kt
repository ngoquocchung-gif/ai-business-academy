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
}
