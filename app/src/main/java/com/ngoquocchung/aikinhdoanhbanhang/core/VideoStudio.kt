package com.ngoquocchung.aikinhdoanhbanhang.core

enum class Cast(val label: String, val rule: String) {
    PRODUCT("Chỉ sản phẩm", "No people, no hands, no body parts anywhere in the video. Only the product and its surroundings."),
    MODEL("Có người mẫu", "One adult Vietnamese model, clearly over 25, fully and modestly dressed, uses or wears the product naturally. Not a celebrity, not resembling any real person."),
    HANDS("Chỉ bàn tay", "Only the hands of one adult are visible, never a face. The hands handle the product naturally, five fingers each."),
}
data class VideoStyle(val name: String, val cast: Cast, val idea: String)
data class VideoSpec(val cast: Cast, val styles: List<VideoStyle>, val seconds: Int, val ratio: String, val product: String, val note: String)

/** Một prompt video do Gemini viết. [prompt] tiếng Anh để máy dựng video hiểu đúng nhất, [meaning] là nghĩa tiếng Việt cho người dùng đọc. */
data class VideoPrompt(val name: String, val prompt: String, val meaning: String, val tip: String)

object VideoStudio {
    /** Flow bản Veo Lite làm 4, 6, 8 giây; bản Omni Flash làm tới 10 giây. */
    val seconds = listOf(4, 6, 8, 10)
    val ratios = listOf("9:16", "16:9")
    const val MAX_STYLES = 5

    val styles = listOf(
        VideoStyle("Xoay chậm một vòng", Cast.PRODUCT, "product turns slowly a full circle on a clean studio background"),
        VideoStyle("Treo móc, gió nhẹ", Cast.PRODUCT, "product hangs and sways in a light breeze near a bright window"),
        VideoStyle("Lơ lửng tự phồng dáng", Cast.PRODUCT, "product floats in the air and fills into its real shape as if invisible support holds it"),
        VideoStyle("Trải phẳng nhìn từ trên", Cast.PRODUCT, "top-down flat lay, props slide neatly into place around the product"),
        VideoStyle("Cận chất liệu, đường may", Cast.PRODUCT, "macro shot gliding along the material, stitching and small details"),
        VideoStyle("Nắng cửa sổ lướt qua", Cast.PRODUCT, "still product, warm window light sweeps slowly across it"),
        VideoStyle("Bày trong cửa hàng", Cast.PRODUCT, "camera pushes slowly toward the product displayed in a small tidy Vietnamese shop"),
        VideoStyle("Quảng cáo nền màu", Cast.PRODUCT, "bold solid color background, crisp light, one confident camera move like a commercial"),
        VideoStyle("Dạo phố", Cast.MODEL, "model walks on a sunny Vietnamese street, camera tracks alongside"),
        VideoStyle("Sàn diễn", Cast.MODEL, "model walks toward the camera in a minimal studio like a runway show"),
        VideoStyle("Soi gương thử đồ", Cast.MODEL, "model checks the product in a bedroom mirror and smiles"),
        VideoStyle("Xoay người khoe dáng", Cast.MODEL, "model turns once so front, side and back of the product are seen"),
        VideoStyle("Quán cà phê", Cast.MODEL, "model relaxes in a cozy cafe, product clearly visible"),
        VideoStyle("Đi làm, công sở", Cast.MODEL, "model at a bright office, product used in a real work moment"),
        VideoStyle("Tự quay bằng điện thoại", Cast.MODEL, "casual handheld selfie style review, natural light, slight shake"),
        VideoStyle("Búng tay biến đổi", Cast.MODEL, "model snaps fingers and the scene changes to the model using the product"),
        VideoStyle("Mở hộp", Cast.HANDS, "hands open a plain box without any logo and lift the product out"),
        VideoStyle("Vuốt chất liệu", Cast.HANDS, "hands stroke and gently stretch the material to show its feel"),
        VideoStyle("Đưa lên trước ống kính", Cast.HANDS, "hands raise the product toward the camera and tilt it slowly"),
        VideoStyle("Gấp gọn, xếp vào túi", Cast.HANDS, "hands fold or arrange the product neatly and put it in a bag"),
        VideoStyle("Dùng thử tại bàn", Cast.HANDS, "hands use the product at a wooden table in daylight"),
    )
    fun of(cast: Cast) = styles.filter { it.cast == cast }

    fun request(s: VideoSpec): String = buildString {
        append("Look at the attached product photo. Seller's name for it: \"${s.product.replace('"', ' ')}\". Write ${s.styles.size} image-to-video prompts, one per style, in this order:\n")
        s.styles.forEachIndexed { i, v -> append("${i + 1}. ${v.name}: ${v.idea}\n") }
        append("\nEvery prompt must: be in English, 60 to 110 words, start with \"${s.seconds}-second video, ${s.ratio}.\", use the attached photo as the exact product reference, and describe the real product you see (type, color, material, details). ")
        append("Fit exactly one simple action into ${s.seconds} seconds with timing like [0-2s]. State camera move, light, background and natural sound. ")
        append("${s.cast.rule} Never show children. Keep product shape, color, pattern, text and logo unchanged. No added text, captions, watermark or other brands. ")
        append("If a style does not suit this kind of product, adapt it sensibly and keep its spirit. Do not claim effects the photo does not show.\n")
        if (s.note.isNotBlank()) append("Seller's wish, follow it only if it fits the rules above: \"${s.note.replace('"', ' ').take(300)}\"\n")
        append("Return a JSON array. Each item: name (the Vietnamese style name), prompt (English), meaning (Vietnamese, one or two short sentences saying what happens in the video), tip (Vietnamese, one short tip on the photo to use or a mistake to check).")
    }

    /** Ước tính theo giá 720p khoảng 0,10 USD mỗi giây; giá thật do Google quyết định. */
    fun costUsd(seconds: Int): String = "%.1f".format(java.util.Locale.GERMANY, seconds * 0.10)
}
