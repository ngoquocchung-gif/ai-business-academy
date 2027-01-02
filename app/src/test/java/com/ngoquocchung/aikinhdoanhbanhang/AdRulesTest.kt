package com.ngoquocchung.aikinhdoanhbanhang

import com.ngoquocchung.aikinhdoanhbanhang.core.AdRules
import com.ngoquocchung.aikinhdoanhbanhang.core.AdRules.MINUTE
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdRulesTest {
    private val now = 1_000_000 * MINUTE

    @Test fun `ket qua dau tien khong co quang cao`() { assertFalse(AdRules.afterResult(now, 0, 1)); assertTrue(AdRules.afterResult(now, 0, 2)) }
    @Test fun `hai quang cao che man hinh cach nhau it nhat 3 phut`() {
        assertFalse(AdRules.afterResult(now, now - 2 * MINUTE, 9)); assertTrue(AdRules.afterResult(now, now - 3 * MINUTE, 9))
        assertFalse(AdRules.onLaunch(now, now - MINUTE, 9))
    }
    @Test fun `hai lan mo app dau khong co quang cao`() { assertFalse(AdRules.onLaunch(now, 0, 2)); assertTrue(AdRules.onLaunch(now, 0, 3)) }
    @Test fun `sang ung dung khac mot lat thi khong bi quang cao`() {
        assertFalse(AdRules.onReturn(now, now - 9 * MINUTE, 0, 9)); assertTrue(AdRules.onReturn(now, now - 10 * MINUTE, 0, 9)); assertFalse(AdRules.onReturn(now, 0, 0, 9))
    }
    @Test fun `chinh dong ho lui lai khong khoa quang cao mai`() = assertTrue(AdRules.afterResult(now, now + 500 * MINUTE, 9))
    @Test fun `quang cao co thuong gioi han moi ngay`() {
        assertTrue(AdRules.canReward(10, 10, 9)); assertFalse(AdRules.canReward(10, 10, 10)); assertTrue(AdRules.canReward(11, 10, 10))
    }
    @Test fun `quang cao qua han thi bo`() { assertTrue(AdRules.fresh(now, now - MINUTE, AdRules.KEEP)); assertFalse(AdRules.fresh(now, now - 60 * MINUTE, AdRules.KEEP)) }
}
