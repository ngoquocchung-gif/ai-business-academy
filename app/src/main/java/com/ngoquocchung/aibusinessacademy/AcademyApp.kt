package com.ngoquocchung.aibusinessacademy

import android.app.Application
import com.ngoquocchung.aibusinessacademy.ads.AdsManager
import com.ngoquocchung.aibusinessacademy.billing.BillingManager
import com.ngoquocchung.aibusinessacademy.core.GrantVerifier
import com.ngoquocchung.aibusinessacademy.data.AcademyDb
import com.ngoquocchung.aibusinessacademy.data.Analytics
import com.ngoquocchung.aibusinessacademy.data.ContentRepository
import com.ngoquocchung.aibusinessacademy.data.Prefs
import com.ngoquocchung.aibusinessacademy.net.Api
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class Box(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val api = Api(BuildConfig.API_BASE_URL)
    val dao = AcademyDb.open(app).dao()
    val prefs = Prefs(app)
    val content = ContentRepository(app, api)
    val analytics = Analytics(dao, prefs, api)
    val billing = BillingManager(app, prefs, api, GrantVerifier(BuildConfig.GRANT_PUBLIC_KEY), scope)
    val ads by lazy { AdsManager(app, BuildConfig.AD_INTERSTITIAL_ID) }
}

class AcademyApp : Application() {
    val box by lazy { Box(this) }
}
