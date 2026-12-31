package com.ngoquocchung.aikinhdoanhbanhang

import com.ngoquocchung.aikinhdoanhbanhang.core.*
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature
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

    @Test fun `du 405 bai PRO va hon 2000 mau doc duoc`() {
        val names = industries.map { it.id }.toSet() + ""
        val metas = catalog.lessons.filter { !it.free }
        assertEquals(405, metas.size)
        for (m in metas) {
            val text = File(dir, "lessons/${m.id}.json").readText()
            val l = json.decodeFromString(Lesson.serializer(), text)
            assertEquals(m.id, l.id)
            assertEquals(l.id, listOf("intro", "guide", "prompt", "sample", "choice", "result", "checklist"), l.steps.map { it.type })
            assertTrue(l.id, l.steps[1].bullets.size >= 4 && l.steps[3].example.length > 60 && l.steps[3].bullets.isNotEmpty())
            val o = l.steps[4].options; assertTrue("${l.id}: đáp án đúng dễ đoán", o.count { it.ok } == 1 && !o.maxBy { it.text.length }.ok)
            for (i in industries) for (s in l.steps) assertFalse("${l.id} ${i.id}", PromptEngine.fill(s.template + s.body, PromptEngine.vars(Profile(industry = i.id), i)).contains(Regex("\\{\\w+\\}")))
        }
        val all = json.decodeFromString(PromptPack.serializer(), File(dir, "prompts_pro.json").readText()).prompts
        assertEquals(2010, all.map { it.id }.toSet().size)
        assertTrue(all.all { it.industry in names })
        val mine = PromptLibrary.pick(all, PromptLibrary.ALL, "ca_phe", emptySet(), "")
        val other = PromptLibrary.pick(all, PromptLibrary.OTHER, "ca_phe", emptySet(), "")
        assertEquals(2010, mine.size + other.size)
        assertTrue(PromptLibrary.pick(all, PromptLibrary.MINE, "ca_phe", emptySet(), "").all { it.industry == "ca_phe" })
        assertTrue(PromptLibrary.pick(all, "Theo nghề", "ca_phe", emptySet(), "tiệm hoa").size >= 10)
        assertTrue(PromptLibrary.groups(all, "ca_phe").size <= 21)
    }

    @Test fun `dung 5 bai mien phi trong 410 bai`() {
        assert(lessons.size == 5 && catalog.lessons.count { it.free } == 5)
        assertEquals(410, catalog.courses.sumOf { it.count })
        assertEquals(AccessPolicy.freeIds, catalog.lessons.filter { it.free }.map { it.id }.toSet())
    }
    @Test fun `khong mo duoc bai 6 neu chua co PRO`() {
        assertTrue(AccessPolicy.canOpen("nm05", null)); assertFalse(AccessPolicy.canOpen("nm06", null)); assertFalse(AccessPolicy.canOpen("nm1", null))
        val g = Grant(9, true)
        assertTrue(AccessPolicy.canOpen("nm06", g)); assertFalse(AccessPolicy.showAds(g)); assertTrue(AccessPolicy.showAds(null))
    }
    @Test fun `app co du bai trong danh muc`() = assertEquals(catalog.lessons.map { it.id }.toSet(), File(dir, "lessons").list()!!.map { it.removeSuffix(".json") }.toSet())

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
        assertEquals("Bán Áo dài lụa giá 900.000đ cho [điền khách hàng]", PromptEngine.fill("Bán {san_pham} giá {gia} cho {khach}", v))
        // Ngoặc nhọn hoặc ký tự $ do người dùng gõ không làm hỏng mẫu.
        assertEquals("Giá \$5 {x1}", PromptEngine.fill("Giá {gia}", v + ("gia" to "\$5 {x1}")))
    }
    @Test fun `khong lay gia va uu diem cua hang mau cho mon cua nguoi dung`() {
        for (i in industries) for (mon in i.products.drop(1) + "Món tự ghi") {
            val v = PromptEngine.vars(Profile(industry = i.id, product = mon), i)
            assertEquals(mon, v["san_pham"]); assertEquals("[điền giá bán]", v["gia"]); assertEquals("[điền ưu điểm có thật]", v["uu_diem"])
            assertNotEquals(i.vars["giu_nguyen"], v["giu_nguyen"]); assertNotEquals(i.vars["hoi_tu_van"], v["hoi_tu_van"])
            // Ví dụ trong bài: hoặc trọn món mẫu, hoặc trọn món của người dùng.
            val d = PromptEngine.demo(Profile(industry = i.id, product = mon), i)
            assertEquals(i.products.first(), d["san_pham"]); assertEquals(i.price, d["gia"]); assertEquals(i.advantage, d["uu_diem"])
            assertEquals(mon, PromptEngine.demo(Profile(industry = i.id, product = mon, price = "1đ", advantage = "a"), i)["san_pham"])
        }
        val i = industries.first(); assertEquals(i.price, PromptEngine.vars(Profile(), i)["gia"])
        val all = json.decodeFromString(PromptPack.serializer(), File(dir, "prompts_pro.json").readText()).prompts
        for (n in industries) for (p in all) assertFalse(p.id, Regex("(?<!\\.)\\.\\.(?!\\.)").containsMatchIn(PromptEngine.fill(p.template, PromptEngine.vars(Profile(industry = n.id), n))))
    }
    @Test fun `thong tin san pham khong chen giua cau`() {
        val all = json.decodeFromString(PromptPack.serializer(), File(dir, "prompts_pro.json").readText()).prompts.filter { !it.id.startsWith("b_") }
        for (p in all) assertFalse(p.id, "Sản phẩm: {san_pham}" in p.template.substringBefore("\n\n"))
        assertTrue(AiTools.makesImage(all.first { it.id == "chung_4_039" }.template)); assertTrue(AiTools.makesImage(all.first { it.id == "chung_4_042" }.template))
    }
    @Test fun `tich roi bo tich khong tinh la ngay hoc`() { assertFalse(Habit.active(0, 0)); assertTrue(Habit.active(1, 0)); assertTrue(Habit.active(0, 10)) }
    @Test fun `chuoi ngay hoc`() {
        assertEquals(3, Habit.streak(listOf(8, 9, 10), 10)); assertEquals(2, Habit.streak(listOf(8, 9), 10)); assertEquals(0, Habit.streak(listOf(7, 8), 10))
        assertEquals(3, Habit.longest(listOf(1, 5, 6, 7, 9)))
        val thu5 = java.time.LocalDate.of(2026, 12, 31).toEpochDay(); assertEquals(java.time.LocalDate.of(2026, 12, 28).toEpochDay(), Habit.monday(thu5)); assertEquals(Habit.monday(thu5), Habit.monday(thu5 - 3))
        for (d in 0L..40L) assertEquals(3, Habit.tasks(d).map { it.id }.toSet().size)
    }
    @Test fun `moi prompt mo duoc nhieu cong cu, prompt tao anh khong goi Claude`() {
        assertEquals(listOf("chatgpt", "gemini"), AiTools.suggest("Đổi nền ảnh {san_pham}", "chatgpt"))
        assertEquals(listOf("claude", "chatgpt", "gemini"), AiTools.suggest("Viết kịch bản", "claude"))
        assertEquals(listOf("chatgpt", "claude", "gemini", "capcut"), AiTools.suggest("Tôi có các ảnh", "capcut"))
        assertEquals(listOf("flow", "gemini"), AiTools.suggest(pack.goals.first { it.id == "video_chuyen_dong" }.template, "chatgpt"))
        assertEquals(listOf("chatgpt", "gemini"), AiTools.suggest(pack.goals.first { it.id == "anh_nguoi_mau" }.template, "chatgpt"))
        assertTrue(pack.prompts.all { AiTools.suggest(it.template, it.tool).size >= 2 })
        assertTrue(AiTools.makesImage(pack.prompts.first { it.id == "anh_doi_nen" }.template))
    }
    @Test fun `mat mang thi PRO con giu 7 ngay`() {
        val day = 86_400_000L; val g = Grant(100 * day, true)
        assertEquals(g, AccessPolicy.remembered(g, 106 * day)); assertNull(AccessPolicy.remembered(g, 107 * day))
        assertNull(AccessPolicy.remembered(g, 99 * day)); assertNull(AccessPolicy.remembered(null, day))
        val f = Grant(100 * day, false, true); assertEquals(f, AccessPolicy.remembered(f, 900 * day))
    }
    @Test fun `ma xet duyet sai thi khong mo PRO`() = listOf("", "SAI", "AIKDBH").forEach { assertFalse(ReviewCode.ok(it)) }
    @Test fun `giao dich gia chu ky thi khong mo PRO`() {
        val kp = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val sig = Base64.getEncoder().encodeToString(Signature.getInstance("SHA1withRSA").run { initSign(kp.private); update("{a}".toByteArray()); sign() })
        val c = PurchaseCheck(Base64.getEncoder().encodeToString(kp.public.encoded))
        assertTrue(c.genuine("{a}", sig)); assertFalse(c.genuine("{b}", sig)); assertFalse(c.genuine("{a}", "")); assertFalse(PurchaseCheck("hong").genuine("{a}", sig)); assertTrue(PurchaseCheck("").genuine("{a}", ""))
    }
}
