package com.ngoquocchung.aikinhdoanhbanhang.ads

import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.ngoquocchung.aikinhdoanhbanhang.ui.Main
import com.ngoquocchung.aikinhdoanhbanhang.ui.Quiet
import com.ngoquocchung.aikinhdoanhbanhang.ui.Rule
import com.ngoquocchung.aikinhdoanhbanhang.ui.Second
import com.ngoquocchung.aikinhdoanhbanhang.ui.T
import com.ngoquocchung.aikinhdoanhbanhang.ui.Wait
import com.ngoquocchung.aikinhdoanhbanhang.ui.hue
import com.ngoquocchung.aikinhdoanhbanhang.ui.type

/**
 * Biểu ngữ nằm trên thanh tab. Chiều cao giữ sẵn từ đầu để nội dung không nhảy, và có khoảng trống phía dưới
 * để không ai bấm nhầm quảng cáo khi định bấm tab. Google coi bấm nhầm là vi phạm.
 */
@Composable
fun AdBanner(unit: String, shown: Boolean) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val c = LocalContext.current; val life = LocalLifecycleOwner.current.lifecycle
    val wide = maxWidth.value.toInt()
    val size = remember(wide) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(c, wide) }
    val view = remember(unit, wide) { AdView(c).apply { setAdSize(size); adUnitId = unit; loadAd(AdRequest.Builder().build()) } }
    DisposableEffect(view, shown) {
        // Sang màn hình không có biểu ngữ thì dừng làm mới, để không tính lượt hiển thị mà không ai thấy.
        val watch = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME && shown) view.resume() else if (e == Lifecycle.Event.ON_PAUSE) view.pause() }
        life.addObserver(watch)
        view.visibility = if (shown) View.VISIBLE else View.GONE
        if (shown) view.resume() else view.pause()
        onDispose { life.removeObserver(watch) }
    }
    DisposableEffect(view) { onDispose { view.destroy() } }
    if (shown) Column(Modifier.fillMaxWidth().background(hue.card)) {
        Rule()
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(size.height.dp), contentAlignment = Alignment.Center) {
            // Quay lại tab thì dùng tiếp đúng biểu ngữ cũ, nên phải gỡ nó khỏi chỗ cũ trước.
            AndroidView({ (view.parent as? ViewGroup)?.removeView(view); view })
        }
    }
}

/** Hỏi người dùng muốn xem quảng cáo để dùng thử một lần, hay mở PRO. */
@Composable
fun RewardAsk(name: String, ads: AdsManager, show: () -> Unit, pro: () -> Unit, close: () -> Unit) {
    var waiting by remember { mutableStateOf(false) }; var none by remember { mutableStateOf(false) }
    LaunchedEffect(waiting) { if (waiting) { if (ads.awaitReward()) show() else none = true; waiting = false } }
    AlertDialog(
        onDismissRequest = close, containerColor = hue.card,
        title = { T(name, style = type.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                T("Kiểu này thuộc gói PRO. Xem hết một quảng cáo ngắn thì bạn được dùng miễn phí một lần.")
                if (waiting) Wait("Đang tải quảng cáo...")
                else if (none) T("Lúc này chưa có quảng cáo nào. Bạn thử lại sau ít phút nhé.", color = hue.err)
                if (!waiting) Main(if (none) "Thử lại" else "Xem quảng cáo, dùng 1 lần") { none = false; waiting = true }
                Second("Mở PRO, không quảng cáo") { pro() }
            }
        },
        confirmButton = { Quiet("Để sau", onClick = close) },
    )
}
