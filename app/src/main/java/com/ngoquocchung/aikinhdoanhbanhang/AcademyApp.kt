package com.ngoquocchung.aikinhdoanhbanhang

import android.app.Application
import com.ngoquocchung.aikinhdoanhbanhang.ads.AdsManager
import com.ngoquocchung.aikinhdoanhbanhang.billing.BillingManager
import com.ngoquocchung.aikinhdoanhbanhang.core.Gemini
import com.ngoquocchung.aikinhdoanhbanhang.core.PurchaseCheck
import com.ngoquocchung.aikinhdoanhbanhang.data.AcademyDb
import com.ngoquocchung.aikinhdoanhbanhang.data.ContentRepository
import com.ngoquocchung.aikinhdoanhbanhang.data.KeyVault
import com.ngoquocchung.aikinhdoanhbanhang.data.PendingVideo
import com.ngoquocchung.aikinhdoanhbanhang.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class Box(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val dao = AcademyDb.open(app).dao()
    val prefs = Prefs(app)
    val content = ContentRepository(app)
    val vault = KeyVault(app)
    val pending = PendingVideo(app)
    val gemini = Gemini()
    val billing = BillingManager(app, prefs, PurchaseCheck(BuildConfig.PLAY_LICENSE_KEY), BuildConfig.OPEN_PRO, scope)
    val ads by lazy { AdsManager(app, BuildConfig.AD_INTERSTITIAL_ID) }
}

class AcademyApp : Application() {
    val box by lazy { Box(this) }
}
