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
    private val pack = json.decodeFromString(PromptPack.serializer(), File(dir, "prompts_free.json").readText())

    private val pro = json.decodeFromString(PromptPack.serializer(), File(dir, "prompts_pro.json").readText()).prompts

    @Test fun `kho cong cu du va loc dung nganh`() {
        val names = industries.map { it.id }.toSet() + ""; val all = pack.prompts + pro
        assertEquals(2010, pro.size); assertEquals(all.size, all.map { it.id }.toSet().size); assertTrue(all.all { it.industry in names })
        val mine = PromptLibrary.pick(all, PromptLibrary.ALL, "ca_phe", emptySet(), ""); val other = PromptLibrary.pick(all, PromptLibrary.OTHER, "ca_phe", emptySet(), "")
        assertEquals(all.size, mine.size + other.size); assertTrue(PromptLibrary.pick(all, PromptLibrary.MINE, "ca_phe", emptySet(), "").all { it.industry == "ca_phe" })
        // Gõ không dấu cũng ra, và tìm cả trong nội dung.
        assertTrue(PromptLibrary.pick(all, PromptLibrary.ALL, "khac", emptySet(), "khach").size > 200)
        assertEquals(PromptLibrary.pick(all, PromptLibrary.ALL, "khac", emptySet(), "đổi nền"), PromptLibrary.pick(all, PromptLibrary.ALL, "khac", emptySet(), "doi nen"))
        for (i in industries) for (p in all) assertFalse(p.id, Regex("\\{[a-z_]+\\}").containsMatchIn(PromptEngine.fill(p.template, PromptEngine.vars(Profile(industry = i.id), i))))
    }
    @Test fun `cong cu nao cung co nhom viec va noi ro nhan duoc gi`() {
        val all = pack.prompts + pro; val ids = Need.entries.map { it.id }.toSet()
        for (p in all) { assertTrue(p.id, p.need in ids); assertTrue(p.id, p.gives.length in 20..110); assertFalse(p.id, Regex("[\\[\\]{}]").containsMatchIn(p.gives)) }
        for (n in Need.entries) {
            val top = PromptLibrary.ofNeed(all, n, PromptLibrary.TOP, "khac"); assertTrue(n.label, top.size in 6..9); assertEquals((1..top.size).toList(), top.map { it.top })
            assertEquals(PromptLibrary.TOP, PromptLibrary.tabs(all, n, "khac").first())
            // Mọi công cụ của nhóm đều tới được từ một trong các nhãn.
            assertEquals(all.count { it.need == n.id }, (PromptLibrary.ofNeed(all, n, PromptLibrary.ALL, "ca_phe") + PromptLibrary.ofNeed(all, n, PromptLibrary.OTHER, "ca_phe")).size)
        }
    }
    @Test fun `moi kieu bam mot cai la ra ket qua`() {
        assertEquals(Functions.all.size, Functions.all.map { it.id }.toSet().size)
        val i = industries.first(); val v = PromptEngine.vars(Profile(product = "Mũ len"), i)
        for (k in listOf(Kind.IMAGE, Kind.VIDEO)) for (c in Cast.entries) { val list = Functions.of(k, c); assertTrue(list.size >= 5); assertEquals(1, list.count { it.free }.coerceAtMost(1)) }
        assertTrue(Functions.of(Kind.TEXT, null).size >= 12)
        for (f in Functions.all) {
            val o = Options(ratio = "1:1", seconds = 10, backdrop = "Quán cà phê", note = "màu be"); val ready = Functions.ready(f, o, v)
            assertTrue(f.id, f.idea.drop(1) in ready && "màu be" in ready)
            when (f.kind) {
                Kind.TEXT -> assertTrue(f.id, "Mũ len" in ready && "Nhìn kỹ ảnh" in Functions.writeRequest(f, o, v, true) && "ảnh" !in Functions.writeRequest(f, o, v, false).substringBefore(f.idea))
                Kind.VIDEO -> { assertTrue(f.id, "dài 10 giây" in ready && "Không có trẻ em" in ready && f.cast!!.rule in ready); assertTrue(f.id, "10-second video, 9:16." in Functions.promptRequest(f, o, "Mũ len")) }
                Kind.IMAGE -> { assertTrue(f.id, "tỷ lệ 1:1" in ready && "quán cà phê" in ready); assertTrue(f.id, "Mũ len" in Functions.promptRequest(f, o, "Mũ len") && "JSON" in Functions.promptRequest(f, o, "Mũ len")) }
            }
        }
    }
    @Test fun `o nao cung co loi giai thich de hieu`() {
        for (i in industries) { for (h in listOf(Hints.customer(i.id), Hints.advantage(i.id))) assertTrue(i.id, h.picks.size >= 5); assertTrue(Hints.price(i.id).example.isNotEmpty()) }
        for (p in pack.prompts + pro) for (s in Blanks.slots(PromptEngine.fill(p.template, PromptEngine.vars(Profile(industry = industries.last().id, product = "Món lạ"), industries.last())))) {
            val h = Hints.of(s.name, s.label, "khac"); assertTrue("${p.id} ${s.name}", h.help.length > 15 && h.example.isNotEmpty() && h.label.isNotEmpty())
        }
        assertEquals("Giá bán cho khách", Hints.of(Hints.PRICE, "x", "khac").label)
        val one = Hints.toggle("", "vải mát"); assertEquals("vải mát, có size XL", Hints.toggle(one, "có size XL")); assertEquals("", Hints.toggle(one, "vải mát"))
        assertEquals("gần trường, gần chợ, có sổ", Hints.toggle("gần trường, gần chợ", "có sổ")); assertEquals("có sổ", Hints.toggle("gần trường, gần chợ, có sổ", "gần trường, gần chợ"))
    }
    @Test fun `quay va live du viec cho tung buoc`() {
        val all = (pack.prompts + pro).distinctBy { it.id }
        for ((isLive, steps) in listOf(true to Studio.live, false to Studio.video)) {
            for (s in steps) for (id in s.ids) assertTrue("${s.name} $id", all.any { it.id == id && it.need == "video" })
            for (i in industries) for (s in steps) { val t = Studio.tools(s, all, i.id, isLive); assertTrue(t.size >= 3); assertEquals(t.size, t.distinctBy { it.id }.size) }
            assertNotNull(Studio.first(all, isLive)); assertNotNull(Studio.first(pack.prompts, isLive))
        }
        assertEquals("Cảnh 1\nChào cả nhà!\n0-3 giây. Cầm son lên", Studio.spoken("## Cảnh 1\n- **Chào cả nhà!**\n|---|---|\n| 0-3 giây | Cầm son lên |"))
    }
    @Test fun `kieu nao cung co tranh ve duoc`() {
        val s = json.decodeFromString<Map<String, List<String>>>(File(dir, "scenes.json").readText())
        for (f in Functions.all) { assertTrue(f.id, s.containsKey(f.id)); assertEquals(f.id, f.cast == Cast.MODEL, s.containsKey("${f.id}+cam")) }
        for ((id, l) in s) for (x in l) assertTrue("$id $x", Regex("f\\|([0-9A-F]{6}|[0-9A-F]{8})\\|M[^|]+|s\\|([0-9A-F]{6}|[0-9A-F]{8})\\|[0-9.]+\\|M[^|]+|p(\\|-?[0-9.]+){4}").matches(x))
    }
    @Test fun `kieu mien phi dung duoc, kieu PRO phai mua`() {
        val g = Grant(9, true)
        assertTrue(Functions.all.filter { it.free }.all { AccessPolicy.canRun(it, null) }); assertTrue(Functions.all.filter { !it.free }.none { AccessPolicy.canRun(it, null) })
        assertTrue(Functions.all.all { AccessPolicy.canRun(it, g) }); assertFalse(AccessPolicy.showAds(g)); assertTrue(AccessPolicy.showAds(null))
    }
    @Test fun `mau co ngoac vuong thanh o dien`() {
        val t = "Bán {san_pham}. Giá bán: [SỐ]. Lý do trễ [GHI], bình luận [DÁN]."; val s = Blanks.slots(t)
        assertEquals(listOf("Giá bán", "Lý do trễ", "Bình luận"), s.map { it.label.trimEnd(':', ' ') })
        assertEquals("Bán {san_pham}. Giá bán: 5\$. Lý do trễ [GHI], bình luận hay.", Blanks.fill(t, listOf("5\$", " ", "hay")))
        // Giá hỏi một lần dù mẫu nhắc hai lần.
        val twice = "Giá [điền giá bán]. Khách: [GHI]. “[điền giá bán] đắt thế?”"
        assertEquals(listOf("Giá bán", "Khách"), Blanks.slots(twice).map { it.label }); assertEquals("Giá 5k. Khách: An. “5k đắt thế?”", Blanks.fill(twice, listOf("5k", "An")))
        for (p in pro) { val n = Blanks.slots(p.template); assertTrue(p.id, n.all { it.label.isNotBlank() }); assertEquals(p.id, p.template, Blanks.fill(p.template, List(n.size) { "" })) }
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
    /** Máy chủ giả: trả lần lượt từng câu trong [replies], ghi lại yêu cầu nhận được. */
    private fun fake(vararg replies: Pair<Int, String>, discover: Boolean = false, test: (Gemini, List<String>) -> Unit) {
        val seen = java.util.Collections.synchronizedList(mutableListOf<String>())
        java.net.ServerSocket(0, 50, java.net.InetAddress.getByName("127.0.0.1")).use { server ->
            Thread {
                runCatching {
                    for ((code, text) in replies) server.accept().use { s ->
                        val input = s.getInputStream(); val head = StringBuilder()
                        while (!head.endsWith("\r\n\r\n")) head.append(input.read().toChar())
                        val size = Regex("(?i)content-length: (\\d+)").find(head)?.groupValues?.get(1)?.toInt() ?: 0
                        val body = ByteArray(size); var at = 0; while (at < size) at += input.read(body, at, size - at)
                        seen += "$head${String(body)}"; val out = text.toByteArray()
                        s.getOutputStream().run { write("HTTP/1.1 $code X\r\nContent-Length: ${out.size}\r\nConnection: close\r\n\r\n".toByteArray()); write(out); flush() }
                    }
                }
            }.start()
            test(Gemini("http://127.0.0.1:${server.localPort}", discover), seen)
        }
    }
    private fun ok(text: String, end: String = "STOP") = 200 to """{"candidates":[{"content":{"parts":[{"text":"nghĩ thầm","thought":true},{"text":"$text"}]},"finishReason":"$end"}]}"""
    private fun fails(e: AiError, run: () -> Unit) = try { run(); fail("phải báo $e") } catch (x: AiException) { assertEquals(e, x.error) }

    @Test fun `gemini tra loi va nho ca cuoc tro chuyen`() = fake(ok("**Chào** chị")) { g, seen ->
        assertEquals(Reply("Chào chị", false), g.ask("AIzaKHOA", listOf(Turn(true, "Viết \"bài\""), Turn(false, "Bài 1"), Turn(true, "ngắn hơn"))))
        assertTrue(seen[0], "POST /models/${Gemini.models[0]}:generateContent" in seen[0] && "x-goog-api-key: AIzaKHOA" in seen[0] && "\"role\":\"model\"" in seen[0] && "Viết \\\"bài\\\"" in seen[0])
    }
    @Test fun `viet prompt thi khong bat AI nghi lau`() {
        val made = ok("{\\\"prompt\\\":\\\"p\\\",\\\"meaning\\\":\\\"m\\\",\\\"tip\\\":\\\"t\\\"}")
        fake(made) { g, seen -> assertEquals("p", g.make("k", ByteArray(9), "viết").prompt); assertTrue(seen[0], "\"thinkingLevel\":\"${Gemini.level(Gemini.models[0])}\"" in seen[0]) }
        // Bản không nhận mức suy nghĩ thì vẫn ra kết quả, không nhảy sang bản khác.
        fake(400 to "Thinking level is not supported", made) { g, seen -> g.make("k", ByteArray(9), "viết"); assertEquals(Gemini.models[0], g.used); assertFalse("thinkingLevel" in seen[1]) }
        assertEquals("low", Gemini.level("gemini-3.8-flash")); assertEquals("low", Gemini.level("gemini-9-flash"))
    }
    @Test fun `gemini het luot hoac bi go thi sang ban ke`() = fake(429 to "{}", 404 to "{}", ok("Xong", "MAX_TOKENS"), ok("Tiếp")) { g, seen ->
        assertEquals(Reply("Xong", true), g.ask("k", listOf(Turn(true, "a"))))
        // Lần sau dùng ngay bản vừa chạy được.
        g.ask("k", listOf(Turn(true, "a"))); assertTrue(seen[3], Gemini.models[2] in seen[3])
    }
    @Test fun `uu tien ban moi nhat con mien phi roi lui dan`() {
        assertEquals(Gemini.models, Gemini.order(emptySet()))
        val seen = setOf("gemini-5-flash", "gemini-5-flash-lite", "gemini-4-argon", "gemini-5-pro", "gemini-3.7-flash", "gemini-3.8-flash", "gemini-3.1-flash-lite", "gemini-5-flash-image")
        assertEquals(listOf("gemini-5-flash", "gemini-5-flash-lite", "gemini-3.8-flash", "gemini-3.1-flash-lite"), Gemini.order(seen))
        val noon = java.time.ZonedDateTime.of(2026, 12, 31, 22, 0, 0, 0, java.time.ZoneId.of("America/Los_Angeles")).toInstant().toEpochMilli()
        assertEquals(2 * 3_600_000L, Gemini.restFor(429, "quotaId: GenerateRequestsPerDayPerProjectPerModel-FreeTier", noon))
        assertEquals(30_000L, Gemini.restFor(429, "Please retry in 30s.", noon)); assertEquals(86_400_000L, Gemini.restFor(429, "limit: 0, model", noon))
        fake(200 to """{"models":[{"name":"models/gemini-3.8-flash"},{"name":"models/gemini-3.6-flash"}]}""", 429 to "PerDay", ok("a"), ok("b"), discover = true) { g, got ->
            g.ask("k", listOf(Turn(true, "x"))); assertEquals("gemini-3.6-flash", g.used); g.ask("k", listOf(Turn(true, "x")))
            assertTrue(got[1], "gemini-3.8-flash:" in got[1]); assertTrue(got[3], "gemini-3.6-flash:" in got[3])
        }
    }
    @Test fun `gemini bao dung loai loi`() {
        fake(400 to "API_KEY_INVALID") { g, _ -> fails(AiError.KEY) { g.ask("k", listOf(Turn(true, "a"))) } }
        fake(429 to "", 503 to "", 429 to "", 404 to "", 429 to "", 429 to "", 404 to "") { g, _ -> fails(AiError.QUOTA) { g.ask("k", listOf(Turn(true, "a"))) } }
        fake(200 to """{"promptFeedback":{"blockReason":"SAFETY"}}""") { g, _ -> fails(AiError.BLOCKED) { g.ask("k", listOf(Turn(true, "a"))) } }
        fake(*Array(Gemini.models.size) { 200 to "hỏng" }) { g, _ -> fails(AiError.OTHER) { g.ask("k", listOf(Turn(true, "a"))) } }
        fake(400 to "API_KEY_INVALID") { g, _ -> assertEquals(AiError.KEY, g.check("k")) }
    }
    @Test fun `mot ban bi tu choi thi van chay ban mien phi khac`() {
        val paid = """{"error":{"code":400,"message":"billing","status":"FAILED_PRECONDITION"}}"""
        fake(403 to """{"error":{"status":"PERMISSION_DENIED"}}""", 400 to paid, 200 to "hỏng", ok("Được")) { g, _ ->
            assertEquals("Được", g.ask("k", listOf(Turn(true, "a"))).text); assertEquals(Gemini.models[3], g.used); assertEquals("", g.trace)
        }
        // Kiểm tra key bằng câu hỏi thật, từ bản nhẹ trước.
        fake(429 to "", ok("chào")) { g, seen -> assertNull(g.check("k")); assertTrue(seen[0], "${Gemini.models.last()}:generateContent" in seen[0]) }
        val n = Gemini.models.size
        fake(*Array(n) { 403 to """{"error":{"status":"PERMISSION_DENIED","details":[{"reason":"FREE_TIER_VERIFICATION_REQUIRED"}]}}""" }) { g, _ ->
            assertEquals(AiError.VERIFY, g.check("k")); assertTrue(g.trace, "403 PERMISSION_DENIED FREE_TIER_VERIFICATION_REQUIRED" in g.trace)
        }
        fake(*Array(n) { 429 to "Quota exceeded, limit: 0, model" }) { g, _ -> assertEquals(AiError.NOFREE, g.check("k")) }
    }
    @Test fun `chi dung ban mien phi`() {
        for (m in listOf("gemini-4-carbon", "gemini-4-neon", "gemini-4-argon", "gemini-3.1-pro-preview", "gemini-omni-1.2-flash")) { assertFalse(m, m in Gemini.models); assertFalse(m, m in Gemini.order(setOf(m, "gemini-3.8-flash"))) }
    }
    @Test fun `gemini nhin anh roi viet prompt`() = fake(ok("{\\\"prompt\\\":\\\"Tạo một ảnh **mũ len**\\\",\\\"meaning\\\":\\\"Mũ trên bàn\\\",\\\"tip\\\":\\\"\\\"}"), ok("Bài")) { g, seen ->
        assertEquals(Made("Tạo một ảnh **mũ len**", "Mũ trên bàn", ""), g.make("k", byteArrayOf(1, 2, 3), "việc"))
        assertTrue(seen[0], "\"data\":\"AQID\"" in seen[0] && "application/json" in seen[0])
        g.ask("k", listOf(Turn(true, "viết"), Turn(false, "a"), Turn(true, "ngắn hơn")), byteArrayOf(1, 2, 3)); assertEquals(1, Regex("AQID").findAll(seen[1]).count())
    }
    @Test fun `lay key ra khoi doan chu vua dan`() {
        val k = "AIza" + "x".repeat(35)
        assertEquals(k, Gemini.findKey(" key: $k \n")); assertNull(Gemini.findKey("AIza ngắn")); assertFalse(k in Gemini.mask(k))
    }
    @Test fun `prompt can anh hoac tep thi khong chay trong app`() {
        val all = pro.associateBy { it.id }
        for (id in listOf("b_nm13", "b_vp19", "b_tt12", "b_ha08", "b_ha09", "b_ha39", "b_gf01", "b_td21", "chung_4_047", "chung_4_039")) assertFalse(id, AiTools.runsInApp(all.getValue(id).template))
        for (id in listOf("chung_1_001", "b_td25", "chung_3_080", "b_nd01")) assertTrue(id, AiTools.runsInApp(all.getValue(id).template))
        assertTrue(all.values.count { AiTools.runsInApp(it.template) } > 1900)
        for (id in listOf("b_nm13", "b_ha08", "b_ha09", "b_ha39", "chung_4_047")) assertTrue(id, AiTools.readsPhoto(all.getValue(id).template)); assertFalse(AiTools.readsPhoto(all.getValue("b_td25").template))
    }
    @Test fun `viec dang lam do duoc giu nguyen khi app bi tat nen`() {
        val d = Draft(
            "a.jpg", Kind.VIDEO, Cast.entries.last(), Options(ratio = "1:1", note = "màu be"),
            WorkDraft(7, "Nắng sớm", Kind.VIDEO, "b.jpg", "sẵn", "việc", "", 10, "9:16", true, AiError.QUOTA, Made("câu \"lệnh\"\nhai dòng", "nghĩa", "mẹo")),
            ChatDraft(9, "Viết bài", "a.jpg", listOf(Turn(true, "hỏi"), Turn(false, "đáp")), false, null, true, "gemini"),
        )
        assertEquals(d, Draft.unpack(d.pack())); assertEquals(setOf("a.jpg", "b.jpg"), d.photos)
        val long = d.copy(chat = d.chat.copy(turns = listOf(Turn(false, "x".repeat(Draft.LIMIT)))))
        assertEquals(d.work, Draft.unpack(long.pack())!!.work); assertTrue(long.pack().length < Draft.LIMIT)
        assertNull(Draft.unpack(null)); assertNull(Draft.unpack("hỏng"))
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
