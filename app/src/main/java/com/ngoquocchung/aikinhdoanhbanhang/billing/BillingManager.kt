package com.ngoquocchung.aikinhdoanhbanhang.billing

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
import com.ngoquocchung.aikinhdoanhbanhang.core.AccessPolicy
import com.ngoquocchung.aikinhdoanhbanhang.core.Grant
import com.ngoquocchung.aikinhdoanhbanhang.core.Plans
import com.ngoquocchung.aikinhdoanhbanhang.core.PurchaseCheck
import com.ngoquocchung.aikinhdoanhbanhang.core.ReviewCode
import com.ngoquocchung.aikinhdoanhbanhang.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Giá lấy từ Google Play, không ghi cứng trong app. */
data class PlanOffer(val planId: String, val price: String, val micros: Long, val currency: String, internal val token: String?, internal val product: ProductDetails)

enum class BuyState { IDLE, WORKING, PENDING, ACTIVE, FAILED, NOTHING_TO_RESTORE }

/** Hỏi thẳng Google Play trên máy, không qua máy chủ riêng. [open] chỉ bật trong bản chạy thử nội bộ. */
class BillingManager(
    context: Context, private val prefs: Prefs, private val check: PurchaseCheck, private val open: Boolean, private val scope: CoroutineScope,
) : PurchasesUpdatedListener {
    companion object { const val PRODUCT = "pro"; const val FOREVER = Plans.FOREVER; const val MONTHLY = Plans.MONTHLY; const val YEARLY = Plans.YEARLY }

    private val _offers = MutableStateFlow<List<PlanOffer>>(emptyList())
    private val _grant = MutableStateFlow<Grant?>(null)
    private val _state = MutableStateFlow(BuyState.IDLE)
    val offers: StateFlow<List<PlanOffer>> = _offers
    val grant: StateFlow<Grant?> = _grant
    private val _known = MutableStateFlow(false)
    /** Đã đọc xong quyền PRO lưu trên máy. Trước đó [grant] trống chưa có nghĩa là người dùng miễn phí. */
    val known: StateFlow<Boolean> = _known
    val state: StateFlow<BuyState> = _state
    private val lock = Mutex()
    /** Thuê bao đang chạy, cần khi đổi sang gói khác của cùng thuê bao. */
    @Volatile private var subToken: String? = null
    /** Người xét duyệt đã nhập đúng mã: mở PRO tới khi tắt app, không lưu lại. */
    @Volatile private var review = false
    private val kinds = listOf(BillingClient.ProductType.SUBS, BillingClient.ProductType.INAPP)

    private val client = BillingClient.newBuilder(context.applicationContext).setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection().build()

    fun start() {
        scope.launch {
            // Đọc lần xác nhận cũ trước, rồi mới hỏi Google Play, để câu trả lời mới luôn thắng.
            _grant.value = if (open) Grant(System.currentTimeMillis(), true) else AccessPolicy.remembered(prefs.grant.first(), System.currentTimeMillis())
            _known.value = true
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
        if (open) return
        for ((id, kind) in listOf(PRODUCT to BillingClient.ProductType.SUBS, FOREVER to BillingClient.ProductType.INAPP)) {
            val q = QueryProductDetailsParams.newBuilder().setProductList(
                listOf(QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(kind).build()),
            ).build()
            client.queryProductDetailsAsync(q) { result, found ->
                if (result.responseCode != BillingResponseCode.OK) return@queryProductDetailsAsync
                val product = found.productDetailsList.firstOrNull() ?: return@queryProductDetailsAsync
                val once = product.oneTimePurchaseOfferDetails
                val list = if (id == FOREVER) listOfNotNull(once?.let { PlanOffer(FOREVER, it.formattedPrice, it.priceAmountMicros, it.priceCurrencyCode, it.offerToken, product) })
                else product.subscriptionOfferDetails.orEmpty().filter { it.offerId == null }.mapNotNull { o ->
                    val phase = o.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
                    PlanOffer(o.basePlanId, phase.formattedPrice, phase.priceAmountMicros, phase.priceCurrencyCode, o.offerToken, product)
                }
                _offers.update { old -> (old.filter { (it.planId == FOREVER) != (id == FOREVER) } + list).sortedBy { it.micros } }
            }
        }
    }

    fun buy(activity: Activity, offer: PlanOffer) {
        val params = BillingFlowParams.newBuilder().setProductDetailsParamsList(
            listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(offer.product).apply { offer.token?.let { setOfferToken(it) } }.build()),
        ).apply {
            // Đang có thuê bao mà mua gói khác của thuê bao đó thì phải nói rõ là đổi gói. Trả đủ ngay, phần chưa dùng được cộng vào thời hạn.
            val old = subToken
            if (old != null && offer.planId != FOREVER) setSubscriptionUpdateParams(
                BillingFlowParams.SubscriptionUpdateParams.newBuilder().setOldPurchaseToken(old)
                    .setSubscriptionReplacementMode(BillingFlowParams.SubscriptionUpdateParams.ReplacementMode.CHARGE_FULL_PRICE).build(),
            )
        }.build()
        val r = client.launchBillingFlow(activity, params)
        _state.value = if (r.responseCode == BillingResponseCode.OK) BuyState.WORKING else BuyState.FAILED
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingResponseCode.OK -> scope.launch { handle(purchases.orEmpty(), true, full = false); refresh(false) }
            BillingResponseCode.USER_CANCELED -> _state.value = BuyState.IDLE
            BillingResponseCode.ITEM_ALREADY_OWNED -> refresh(true)
            else -> _state.value = BuyState.FAILED
        }
    }

    /** Hỏi lại Google Play: dùng cho nút Khôi phục, và mỗi lần mở app để thấy gia hạn, hết hạn, hoàn tiền. */
    fun refresh(byUser: Boolean) {
        if (open) return
        if (byUser) _state.value = BuyState.WORKING
        ask(kinds, emptyList(), byUser)
    }
    /** Thuê bao và gói trọn đời phải hỏi riêng. Chỉ kết luận khi cả hai câu đều có trả lời. */
    private fun ask(left: List<String>, got: List<Purchase>, byUser: Boolean) {
        if (left.isEmpty()) { scope.launch { handle(got, byUser, full = true) }; return }
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(left.first()).build()) { result, list ->
            if (result.responseCode == BillingResponseCode.OK) ask(left.drop(1), got + list, byUser)
            else if (byUser) _state.value = BuyState.FAILED
        }
    }
    fun unlockForReview(code: String): Boolean = ReviewCode.ok(code).also { if (it) { review = true; _grant.value = _grant.value ?: Grant(System.currentTimeMillis(), false) } }
    fun clearState() { _state.value = BuyState.IDLE }

    /** [full] là danh sách đủ mọi giao dịch; ngược lại chỉ có giao dịch vừa mua. */
    private suspend fun handle(purchases: List<Purchase>, byUser: Boolean, full: Boolean) = lock.withLock {
        val good = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED && (PRODUCT in it.products || FOREVER in it.products) && check.genuine(it.originalJson, it.signature) }
        val paid = good.firstOrNull { FOREVER in it.products } ?: good.firstOrNull()
        val sub = good.firstOrNull { PRODUCT in it.products }
        if (full || sub != null) subToken = sub?.purchaseToken
        val old = _grant.value
        // Vừa mua mà đang chờ thanh toán thì gói đang dùng vẫn còn; chỉ danh sách đủ mới kết luận là hết quyền.
        if (paid != null || full) {
            val now = paid?.let { Grant(System.currentTimeMillis(), sub?.isAutoRenewing ?: (!full && old?.renews == true), FOREVER in it.products || (!full && old?.forever == true)) }
            prefs.saveGrant(now); _grant.value = now ?: if (review) Grant(System.currentTimeMillis(), false) else null
        }
        // Google hoàn tiền sau 3 ngày nếu app không xác nhận đã nhận giao dịch; chưa được thì lần mở app sau làm lại.
        good.filter { !it.isAcknowledged }.forEach { client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(it.purchaseToken).build()) { } }
        when {
            paid != null -> if (byUser) _state.value = BuyState.ACTIVE
            purchases.any { it.purchaseState == Purchase.PurchaseState.PENDING } -> _state.value = BuyState.PENDING
            byUser -> _state.value = BuyState.NOTHING_TO_RESTORE
        }
    }
}
