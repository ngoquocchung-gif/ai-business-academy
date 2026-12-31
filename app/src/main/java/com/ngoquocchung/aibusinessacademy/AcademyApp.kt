package com.ngoquocchung.aibusinessacademy

import android.app.Application
import com.ngoquocchung.aibusinessacademy.ads.AdsManager
import com.ngoquocchung.aibusinessacademy.billing.BillingManager
import com.ngoquocchung.aibusinessacademy.core.PurchaseCheck
import com.ngoquocchung.aibusinessacademy.data.AcademyDb
import com.ngoquocchung.aibusinessacademy.data.ContentRepository
import com.ngoquocchung.aibusinessacademy.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class Box(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val dao = AcademyDb.open(app).dao()
    val prefs = Prefs(app)
    val content = ContentRepository(app)
    val billing = BillingManager(app, prefs, PurchaseCheck(BuildConfig.PLAY_LICENSE_KEY), BuildConfig.OPEN_PRO, scope)
    val ads by lazy { AdsManager(app, BuildConfig.AD_INTERSTITIAL_ID) }
}

class AcademyApp : Application() {
    val box by lazy { Box(this) }
}
