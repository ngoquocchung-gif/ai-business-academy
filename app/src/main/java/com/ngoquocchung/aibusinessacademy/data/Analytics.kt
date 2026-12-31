package com.ngoquocchung.aibusinessacademy.data

import com.ngoquocchung.aibusinessacademy.net.Api
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

/** Chỉ ghi khi người dùng đồng ý. Không bao giờ gửi tên sản phẩm, giá, nội dung hay nhật ký. */
class Analytics(private val dao: AcademyDao, private val prefs: Prefs, private val api: Api) {
    private val lock = Mutex()

    suspend fun log(name: String, detail: String = "") {
        if (!prefs.settings.first().analytics) return
        dao.addEvent(EventRow(name = name, detail = detail, at = System.currentTimeMillis() / 1000))
    }

    suspend fun flush() = lock.withLock {
        if (!api.ready || !prefs.settings.first().analytics) return@withLock
        val rows = dao.events()
        if (rows.isEmpty()) return@withLock
        val id = prefs.installId()
        val body = buildJsonObject {
            put("installId", JsonPrimitive(id))
            put("events", buildJsonArray {
                rows.forEach { r -> add(buildJsonObject { put("name", JsonPrimitive(r.name)); put("detail", JsonPrimitive(r.detail)); put("at", JsonPrimitive(r.at)) }) }
            })
        }
        try { api.post("/v1/events", body.toString()); dao.deleteEvents(rows.last().id) } catch (e: java.io.IOException) { /* gửi lại lần sau */ }
    }
}
