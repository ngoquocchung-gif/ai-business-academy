package com.ngoquocchung.aikinhdoanhbanhang.core

/** Khi nào được hiện quảng cáo. Để riêng ở đây cho dễ chỉnh và kiểm thử. Thời gian tính bằng mili giây. */
object AdRules {
    const val MINUTE = 60_000L
    /** Hai quảng cáo che kín màn hình, kể cả quảng cáo có thưởng, cách nhau ít nhất chừng này. */
    const val GAP = 3 * MINUTE
    /** Rời app lâu chừng này rồi quay lại thì được hiện quảng cáo mở app. Sang ChatGPT hay Flow một lát thì không. */
    const val AWAY = 10 * MINUTE
    /** Hai lần mở app đầu tiên không có quảng cáo, để người mới kịp quen app. */
    const val CALM_LAUNCHES = 2
    /** Kết quả đầu tiên của đời app không kèm quảng cáo. */
    const val CALM_RESULTS = 1
    const val REWARDS_A_DAY = 10
    /** Google cho giữ quảng cáo đã tải tối đa 1 giờ, riêng quảng cáo mở app là 4 giờ. */
    const val KEEP = 55 * MINUTE
    const val KEEP_OPEN = 230 * MINUTE

    /** Chỉnh đồng hồ lùi lại thì không bị khóa quảng cáo mãi. */
    private fun passed(now: Long, since: Long, need: Long) = since == 0L || now < since || now - since >= need

    fun afterResult(now: Long, lastFull: Long, results: Int) = results > CALM_RESULTS && passed(now, lastFull, GAP)
    fun onLaunch(now: Long, lastFull: Long, launches: Int) = launches > CALM_LAUNCHES && passed(now, lastFull, GAP)
    fun onReturn(now: Long, leftAt: Long, lastFull: Long, launches: Int) = leftAt != 0L && now - leftAt >= AWAY && onLaunch(now, lastFull, launches)
    fun canReward(today: Long, day: Long, count: Int) = day != today || count < REWARDS_A_DAY
    fun fresh(now: Long, loadedAt: Long, keep: Long) = now >= loadedAt && now - loadedAt < keep
}
