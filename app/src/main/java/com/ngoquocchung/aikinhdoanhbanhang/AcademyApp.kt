package com.ngoquocchung.aikinhdoanhbanhang

import android.app.Application
import com.ngoquocchung.aikinhdoanhbanhang.ads.AdUnits
import com.ngoquocchung.aikinhdoanhbanhang.ads.AdsManager
import com.ngoquocchung.aikinhdoanhbanhang.billing.BillingManager
import com.ngoquocchung.aikinhdoanhbanhang.core.Gemini
import com.ngoquocchung.aikinhdoanhbanhang.core.GuideCall
import com.ngoquocchung.aikinhdoanhbanhang.core.PurchaseCheck
import com.ngoquocchung.aikinhdoanhbanhang.data.AcademyDb
import com.ngoquocchung.aikinhdoanhbanhang.data.ContentRepository
import com.ngoquocchung.aikinhdoanhbanhang.data.KeyVault
import com.ngoquocchung.aikinhdoanhbanhang.data.PhoneSound
import com.ngoquocchung.aikinhdoanhbanhang.data.PhotoStore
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
    val gemini = Gemini(BuildConfig.GEMINI_ROOT + "/v1beta")
    val guide = GuideCall(scope, PhoneSound(app), BuildConfig.GEMINI_ROOT)
    val photos = PhotoStore(app)
    val billing = BillingManager(app, prefs, PurchaseCheck(BuildConfig.PLAY_LICENSE_KEY), BuildConfig.OPEN_PRO, scope)
    val ads by lazy { AdsManager(app, AdUnits(BuildConfig.AD_INTERSTITIAL_ID, BuildConfig.AD_REWARD_ID, BuildConfig.AD_BANNER_ID, BuildConfig.AD_OPEN_ID)) }
}

class AcademyApp : Application() {
    val box by lazy { Box(this) }
}
