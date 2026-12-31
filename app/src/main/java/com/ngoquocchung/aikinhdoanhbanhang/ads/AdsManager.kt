package com.ngoquocchung.aikinhdoanhbanhang.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/** Quảng cáo chỉ hiện sau khi xem xong một kết quả, cách nhau ít nhất 10 phút, và không bao giờ mở khóa PRO. */
class AdsManager(context: Context, private val unitId: String) {
    private val app = context.applicationContext
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(app)
    private var ad: InterstitialAd? = null
    private var started = false
    private var lastShown = 0L
    val enabled: Boolean = unitId.isNotBlank()
    val privacyOptionsNeeded: Boolean
        get() = enabled && consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    /** Gọi khi người dùng miễn phí mở một kết quả, không gọi lúc mở app. */
    fun prepare(activity: Activity) {
        if (!enabled) return
        consent.requestConsentInfoUpdate(
            activity, ConsentRequestParameters.Builder().build(),
            { UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { load() } }, { load() },
        )
    }
    fun showPrivacyOptions(activity: Activity) = UserMessagingPlatform.showPrivacyOptionsForm(activity) { }

    private fun load() {
        if (!consent.canRequestAds() || ad != null) return
        if (!started) { started = true; MobileAds.initialize(app) { } }
        InterstitialAd.load(app, unitId, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(loaded: InterstitialAd) { ad = loaded }
            override fun onAdFailedToLoad(error: LoadAdError) { ad = null }
        })
    }

    fun afterResult(activity: Activity, allowed: Boolean, next: () -> Unit) {
        val ready = ad
        val now = System.currentTimeMillis()
        if (!allowed || ready == null || now - lastShown < 10 * 60_000L) { next(); return }
        ad = null; lastShown = now
        ready.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { next() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { next() }
        }
        ready.show(activity)
    }
}
