package com.ngoquocchung.aikinhdoanhbanhang.core

data class DayStat(val day: Long, val minutes: Int, val xp: Int)
data class Badge(val name: String, val how: String, val icon: String, val earned: Boolean)
data class Task(val id: String, val text: String, val xp: Int)

object Habit {
    const val LESSON_XP = 50

    /** Ngày hôm nay chưa học thì chuỗi vẫn giữ tới hết ngày. */
    fun streak(days: Collection<Long>, today: Long): Int {
        val set = days.toSet()
        var d = if (today in set) today else today - 1
        var n = 0
        while (d in set) { n++; d-- }
        return n
    }

    fun longest(days: Collection<Long>): Int {
        var best = 0; var run = 0; var prev = Long.MIN_VALUE
        for (d in days.toSortedSet()) { run = if (d == prev + 1) run + 1 else 1; best = maxOf(best, run); prev = d }
        return best
    }

    /** Thứ Hai của tuần chứa [day]. Ngày 0 (1/1/1970) là thứ Năm. */
    fun monday(day: Long): Long = day - Math.floorMod(day + 3, 7L)

    private val pool = listOf(
        Task("hoc", "Học hoặc ôn một bài", 10), Task("mo_dau", "Nhờ AI viết 3 câu mở đầu mới", 10),
        Task("chup", "Chụp 3 ảnh sản phẩm cạnh cửa sổ", 15), Task("khach", "Trả lời một khách bằng mẫu đã lưu", 10),
        Task("binh_luan", "Trả lời hết bình luận hôm qua", 10), Task("ghi", "Ghi một dòng vào Nhật ký thực hành", 10),
        Task("doc_to", "Đọc to một kịch bản và bấm giờ", 10), Task("lich", "Thêm một nội dung vào Lịch đăng", 10),
        Task("sua", "Sửa một bài cũ cho ngắn hơn", 15),
    )
    fun tasks(day: Long): List<Task> = List(3) { pool[Math.floorMod(day * 3 + it, pool.size.toLong()).toInt()] }

    fun badges(done: Set<String>, days: Collection<Long>, journal: Int): List<Badge> = listOf(
        Badge("Khai trương", "Xong bài 1", "shop", "nm01" in done),
        Badge("Thợ ảnh", "Xong bài 2", "camera", "nm02" in done),
        Badge("Đạo diễn", "Xong bài 3", "video", "nm03" in done),
        Badge("Khéo nói", "Xong bài 4", "chat", "nm04" in done),
        Badge("Sáng đèn", "Xong 5 bài đầu", "star", AccessPolicy.freeIds.all { it in done }),
        Badge("Đủ 7 ngày", "Học 7 ngày liền", "calendar", longest(days) >= 7),
        Badge("Chăm ghi", "Lưu 10 kết quả", "pen", journal >= 10),
    )
}
