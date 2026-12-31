package com.ngoquocchung.aibusinessacademy.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.ngoquocchung.aibusinessacademy.core.AccessPolicy
import com.ngoquocchung.aibusinessacademy.core.Grant
import com.ngoquocchung.aibusinessacademy.core.PurchaseCheck
import com.ngoquocchung.aibusinessacademy.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Giá lấy từ Google Play, không ghi cứng trong app. */
data class PlanOffer(val planId: String, val price: String, val micros: Long, val currency: String, internal val token: String, internal val product: ProductDetails)

enum class BuyState { IDLE, WORKING, PENDING, ACTIVE, FAILED, NOTHING_TO_RESTORE }

/** Hỏi thẳng Google Play trên máy, không qua máy chủ riêng. [open] chỉ bật trong bản chạy thử nội bộ. */
class BillingManager(
    context: Context, private val prefs: Prefs, private val check: PurchaseCheck, private val open: Boolean, private val scope: CoroutineScope,
) : PurchasesUpdatedListener {
    companion object { const val PRODUCT = "pro"; const val MONTHLY = "pro-thang"; const val YEARLY = "pro-nam" }

    private val _offers = MutableStateFlow<List<PlanOffer>>(emptyList())
    private val _grant = MutableStateFlow<Grant?>(null)
    private val _state = MutableStateFlow(BuyState.IDLE)
    val offers: StateFlow<List<PlanOffer>> = _offers
    val grant: StateFlow<Grant?> = _grant
    val state: StateFlow<BuyState> = _state
    private val lock = Mutex()

    private val client = BillingClient.newBuilder(context.applicationContext).setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection().build()

    fun start() {
        scope.launch {
            // Đọc lần xác nhận cũ trước, rồi mới hỏi Google Play, để câu trả lời mới luôn thắng.
            _grant.value = if (open) Grant(System.currentTimeMillis(), true) else AccessPolicy.remembered(prefs.grant.first(), System.currentTimeMillis())
            if (open) return@launch
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (result.responseCode == BillingResponseCode.OK) { queryOffers(); refresh(false) }
                }
                override fun onBillingServiceDisconnected() = Unit
            })
        }
    }

    fun queryOffers() {
        val q = QueryProductDetailsParams.newBuilder().setProductList(
            listOf(QueryProductDetailsParams.Product.newBuilder().setProductId(PRODUCT).setProductType(BillingClient.ProductType.SUBS).build()),
        ).build()
        client.queryProductDetailsAsync(q) { result, found ->
            if (result.responseCode != BillingResponseCode.OK) return@queryProductDetailsAsync
            val product = found.productDetailsList.firstOrNull() ?: return@queryProductDetailsAsync
            _offers.value = product.subscriptionOfferDetails.orEmpty().filter { it.offerId == null }.mapNotNull { o ->
                val phase = o.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
                PlanOffer(o.basePlanId, phase.formattedPrice, phase.priceAmountMicros, phase.priceCurrencyCode, o.offerToken, product)
            }.sortedByDescending { it.micros }
        }
    }

    fun buy(activity: Activity, offer: PlanOffer) {
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(offer.product).setOfferToken(offer.token).build()),
        ).build()
        val r = client.launchBillingFlow(activity, params)
        _state.value = if (r.responseCode == BillingResponseCode.OK) BuyState.WORKING else BuyState.FAILED
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingResponseCode.OK -> scope.launch { handle(purchases.orEmpty(), true) }
            BillingResponseCode.USER_CANCELED -> _state.value = BuyState.IDLE
            BillingResponseCode.ITEM_ALREADY_OWNED -> refresh(true)
            else -> _state.value = BuyState.FAILED
        }
    }

    /** Hỏi lại Google Play: dùng cho nút Khôi phục, và mỗi lần mở app để thấy gia hạn, hết hạn, hoàn tiền. */
    fun refresh(byUser: Boolean) {
        if (open) return
        if (byUser) _state.value = BuyState.WORKING
        val p = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        client.queryPurchasesAsync(p) { result, list ->
            if (result.responseCode == BillingResponseCode.OK) scope.launch { handle(list, byUser) }
            else if (byUser) _state.value = BuyState.FAILED
        }
    }
    fun clearState() { _state.value = BuyState.IDLE }

    private suspend fun handle(purchases: List<Purchase>, byUser: Boolean) = lock.withLock {
        val paid = purchases.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED && PRODUCT in it.products && check.genuine(it.originalJson, it.signature) }
        val now = paid?.let { Grant(System.currentTimeMillis(), it.isAutoRenewing) }
        prefs.saveGrant(now); _grant.value = now
        // Google hoàn tiền sau 3 ngày nếu app không xác nhận đã nhận giao dịch; chưa được thì lần mở app sau làm lại.
        if (paid != null && !paid.isAcknowledged) client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(paid.purchaseToken).build()) { }
        when {
            paid != null -> if (byUser) _state.value = BuyState.ACTIVE
            purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING } -> _state.value = BuyState.PENDING
            byUser -> _state.value = BuyState.NOTHING_TO_RESTORE
        }
    }
}
