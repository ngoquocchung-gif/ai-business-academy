package com.ngoquocchung.aibusinessacademy.net

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HttpError(val code: Int) : IOException("HTTP $code")

/** Gọi máy chủ Cloudflare Workers. Địa chỉ trống nghĩa là bản build chưa nối máy chủ. */
class Api(base: String) {
    private val root = base.trimEnd('/')
    val ready: Boolean = root.startsWith("https://")

    suspend fun get(path: String, bearer: String? = null): String = call("GET", path, null, bearer)
    suspend fun post(path: String, body: String): String = call("POST", path, body, null)

    private suspend fun call(method: String, path: String, body: String?, bearer: String?): String = withContext(Dispatchers.IO) {
        if (!ready) throw IOException("Chưa cấu hình máy chủ")
        val c = URL(root + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method; c.connectTimeout = 10_000; c.readTimeout = 20_000
            c.setRequestProperty("Accept", "application/json")
            if (bearer != null) c.setRequestProperty("Authorization", "Bearer $bearer")
            if (body != null) {
                c.doOutput = true; c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                c.outputStream.use { it.write(body.toByteArray()) }
            }
            if (c.responseCode !in 200..299) throw HttpError(c.responseCode)
            c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }
}
