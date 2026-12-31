package com.ngoquocchung.aibusinessacademy

import com.ngoquocchung.aibusinessacademy.core.*
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class CoreTest {
    private val dir = File("src/main/assets/content")
    private val json = Json
    private val industries = json.decodeFromString(ListSerializer(Industry.serializer()), File(dir, "industries.json").readText())
    private val lessons = AccessPolicy.freeIds.map { json.decodeFromString(Lesson.serializer(), File(dir, "lessons/$it.json").readText()) }
    private val catalog = json.decodeFromString(Catalog.serializer(), File(dir, "catalog.json").readText())
    private val pack = json.decodeFromString(PromptPack.serializer(), File(dir, "prompts_free.json").readText())

    @Test fun `dung 5 bai mien phi trong 400 bai`() {
        assert(lessons.size == 5 && catalog.lessons.count { it.free } == 5)
        assertEquals(400, catalog.courses.sumOf { it.count })
        assertEquals(AccessPolicy.freeIds, catalog.lessons.filter { it.free }.map { it.id }.toSet())
    }
    @Test fun `khong mo duoc bai 6 neu chua co PRO`() {
        assertTrue(AccessPolicy.canOpen("nm05", null)); assertFalse(AccessPolicy.canOpen("nm06", null)); assertFalse(AccessPolicy.canOpen("nm1", null))
        val g = Grant("a", "pro-nam", "x", 9)
        assertTrue(AccessPolicy.canOpen("nm06", g)); assertFalse(AccessPolicy.showAds(g)); assertTrue(AccessPolicy.showAds(null))
    }
    @Test fun `noi dung PRO khong nam trong app`() = assertEquals(AccessPolicy.freeIds, File(dir, "lessons").list()!!.map { it.removeSuffix(".json") }.toSet())

    @Test fun `moi bai du phan bat buoc`() = lessons.forEach { l ->
        val types = l.steps.map { it.type }
        for (t in listOf("intro", "prompt", "choice", "result", "checklist")) assertTrue("${l.id} thieu $t", t in types)
        assertEquals("checklist", types.last())
        l.steps.filter { it.type == "choice" }.forEach { assertEquals(1, it.options.count { o -> o.ok }) }
        l.steps.flatMap { it.scenes }.let { s -> if (s.isNotEmpty()) { assertEquals(0, s.first().start); assertEquals(30, s.last().end) } }
    }
    @Test fun `khong nganh nao con cho trong chua dien`() {
        for (i in industries) {
            val v = PromptEngine.vars(Profile(industry = i.id), i)
            for (l in lessons) for (s in l.steps) {
                val all = listOf(s.title, s.body, s.example, s.tip, s.saveTitle, if (s.bullets.isEmpty() || s.type != "prompt") s.template else "") + s.bullets + s.options.flatMap { listOf(it.text, it.why) } +
                    s.scenes.flatMap { listOf(it.shoot, it.say) } + s.chats.flatMap { listOf(it.message, it.good, it.bad, it.whyGood, it.whyBad) } + s.days.flatMap { listOf(it.title, it.detail) }
                all.forEach { t -> val out = PromptEngine.fill(t, v); assertFalse("${i.id}/${l.id}: $out", "[CẦN ĐIỀN]" in out || Regex("\\{[a-z_]+\\}").containsMatchIn(out)) }
            }
            pack.prompts.forEach { p -> assertFalse(p.id, "[CẦN ĐIỀN]" in PromptEngine.fill(p.template, v)) }
        }
    }
    @Test fun `thong tin nguoi dung thay cho vi du`() {
        val i = industries.first(); val v = PromptEngine.vars(Profile(product = " Áo dài lụa ", price = "900.000đ"), i)
        assertEquals("Bán Áo dài lụa giá 900.000đ cho ${i.customer}", PromptEngine.fill("Bán {san_pham} giá {gia} cho {khach}", v))
        // Ngoặc nhọn hoặc ký tự $ do người dùng gõ không làm hỏng mẫu.
        assertEquals("Giá \$5 {x1}", PromptEngine.fill("Giá {gia}", v + ("gia" to "\$5 {x1}")))
    }
    @Test fun `chuoi ngay hoc`() {
        assertEquals(3, Habit.streak(listOf(8, 9, 10), 10)); assertEquals(2, Habit.streak(listOf(8, 9), 10)); assertEquals(0, Habit.streak(listOf(7, 8), 10))
        assertEquals(3, Habit.longest(listOf(1, 5, 6, 7, 9)))
        val thu5 = java.time.LocalDate.of(2026, 12, 31).toEpochDay(); assertEquals(java.time.LocalDate.of(2026, 12, 28).toEpochDay(), Habit.monday(thu5)); assertEquals(Habit.monday(thu5), Habit.monday(thu5 - 3))
        for (d in 0L..40L) assertEquals(3, Habit.tasks(d).map { it.id }.toSet().size)
    }
    @Test fun `giay quyen chi hop le khi dung chu ky, dung may, con han`() {
        val kp = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        val u = Base64.getUrlEncoder().withoutPadding()
        val body = u.encodeToString("""{"sub":"may-1","plan":"pro-nam","state":"ACTIVE","exp":1000,"th":"x"}""".toByteArray())
        repeat(50) { // chữ ký ngẫu nhiên, thử nhiều lần để gặp số có byte 0 ở đầu
            val raw = Signature.getInstance("SHA256withECDSAinP1363Format").run { initSign(kp.private); update(body.toByteArray()); sign() }
            val token = body + "." + u.encodeToString(raw)
            val v = GrantVerifier(Base64.getEncoder().encodeToString(kp.public.encoded))
            assertNotNull(v.verify(token, "may-1", 999))
            if (it == 0) {
                assertNull(v.verify(token, "may-2", 999)); assertNull(v.verify(token, "may-1", 1000)); assertNull(v.verify("", "may-1", 1))
                assertNull(v.verify(u.encodeToString("""{"sub":"may-1","plan":"","state":"","exp":9999}""".toByteArray()) + "." + u.encodeToString(raw), "may-1", 1)); assertNull(GrantVerifier("").verify(token, "may-1", 1))
            }
        }
    }
}
