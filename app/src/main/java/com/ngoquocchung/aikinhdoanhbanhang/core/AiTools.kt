package com.ngoquocchung.aikinhdoanhbanhang.core

/** Chọn công cụ hợp với từng prompt. Prompt nào cũng dùng được ở nhiều nơi, không gắn với riêng một hãng. */
object AiTools {
    private val image = Regex("^(Dùng ảnh|Trong ảnh|Tạo (\\d+ )?(ảnh|hình|phiên bản nền)|Đặt \\{san_pham\\} (từ ảnh|lên nền|cạnh)|Tạo (cảnh|hai ảnh|\\d+ bối cảnh)|Xóa \\[VẬT\\]|Chỉnh ảnh|Vẽ hình|Đổi nền|Tách \\{san_pham\\}|Ảnh 1 là|Ảnh vừa tạo)")

    /** Prompt yêu cầu AI trả về một bức ảnh. */
    fun makesImage(template: String) = image.containsMatchIn(template)

    fun makesVideo(template: String) = template.startsWith("Tạo video")

    /** Gemini trong app chỉ nhận chữ: prompt tạo ảnh, tạo video hoặc cần gửi kèm ảnh, tệp thì phải mở công cụ ngoài. */
    fun runsInApp(template: String) = !makesImage(template) && !makesVideo(template) && !needsFile.containsMatchIn(template)
    private val needsFile = Regex("(ảnh|tài liệu|phiếu|bảng)[^.\\n]{0,60}đính kèm|\\[ĐÍNH KÈM\\]|^Tôi (gửi \\[SỐ\\] ảnh|đính kèm)|^Đây là ảnh", RegexOption.IGNORE_CASE)

    /** Công cụ đọc ảnh: khách đưa ảnh vào thì Gemini trong app xem được. */
    fun readsPhoto(template: String) = readsPhoto.containsMatchIn(template)
    private val readsPhoto = Regex("(ảnh|phiếu)[^.\\n]{0,60}đính kèm|ảnh \\[ĐÍNH KÈM\\]|^Đây là ảnh", RegexOption.IGNORE_CASE)
    fun kindOf(template: String) = if (makesVideo(template)) Kind.VIDEO else if (makesImage(template)) Kind.IMAGE else Kind.TEXT
}
