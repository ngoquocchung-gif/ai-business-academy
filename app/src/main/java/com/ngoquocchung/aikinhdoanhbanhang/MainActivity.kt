package com.ngoquocchung.aikinhdoanhbanhang

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.first
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ngoquocchung.aikinhdoanhbanhang.ads.AdBanner
import com.ngoquocchung.aikinhdoanhbanhang.ads.RewardAsk
import com.ngoquocchung.aikinhdoanhbanhang.core.AccessPolicy
import com.ngoquocchung.aikinhdoanhbanhang.ui.AcademyTheme
import com.ngoquocchung.aikinhdoanhbanhang.ui.GeminiScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.KeyScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.GuideAsk
import com.ngoquocchung.aikinhdoanhbanhang.ui.GuideBar
import com.ngoquocchung.aikinhdoanhbanhang.ui.Ico
import com.ngoquocchung.aikinhdoanhbanhang.ui.InfoScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.Job
import com.ngoquocchung.aikinhdoanhbanhang.ui.JournalScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.LegalScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.MainViewModel
import com.ngoquocchung.aikinhdoanhbanhang.core.Kind
import com.ngoquocchung.aikinhdoanhbanhang.ui.HomeScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.ReadScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.StudioScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.MakeScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.Mango
import com.ngoquocchung.aikinhdoanhbanhang.ui.Night
import com.ngoquocchung.aikinhdoanhbanhang.ui.Pink
import com.ngoquocchung.aikinhdoanhbanhang.ui.PracticeScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.ProScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.ProfileScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.RestoreScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.ResultScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.Rule
import com.ngoquocchung.aikinhdoanhbanhang.ui.STAY
import com.ngoquocchung.aikinhdoanhbanhang.ui.SetupScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.ToolScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.ToolsScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.Ui
import com.ngoquocchung.aikinhdoanhbanhang.ui.clipText
import com.ngoquocchung.aikinhdoanhbanhang.ui.hue
import com.ngoquocchung.aikinhdoanhbanhang.ui.type
import com.ngoquocchung.aikinhdoanhbanhang.work.Reminder

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    /** Còn giữ màn hình chờ để hiện quảng cáo mở app. */
    private var waiting by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Chỉ khi mở app mới hoàn toàn, không phải lúc xoay máy hay Android dựng lại màn hình cũ.
        if (savedInstanceState == null && vm.box.ads.launched()) waiting = true
        setContent {
            val u by vm.ui.collectAsStateWithLifecycle()
            AcademyTheme(u.settings.theme) {
                when {
                    !u.ready -> Box(Modifier.fillMaxSize().background(hue.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    !u.profile.onboarded -> { BarIcons(light = true); SetupScreen(u, true, { vm.saveProfile(it.copy(onboarded = true)) }, {}) }
                    waiting -> {
                        Box(Modifier.fillMaxSize().background(hue.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        LaunchedEffect(Unit) {
                            vm.box.billing.known.first { it }
                            if (AccessPolicy.showAds(vm.box.billing.grant.value)) {
                                vm.box.ads.prepare(this@MainActivity)
                                vm.box.ads.openFirst(this@MainActivity, { lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) })
                            }
                            waiting = false
                        }
                    }
                    else -> Shell(u)
                }
            }
        }
    }
    override fun onStart() {
        super.onStart(); vm.guide.away(false)
        // Đang nói với trợ lý, chờ Gemini viết hoặc vừa đi lấy khóa về thì không ngắt bằng quảng cáo.
        val free = vm.box.billing.known.value && AccessPolicy.showAds(vm.box.billing.grant.value)
        vm.box.ads.returned(this, free && !waiting && !vm.guide.ui.value.on && !vm.work.value.busy && !vm.chat.value.busy && !vm.box.vault.waiting)
    }
    override fun onStop() { vm.guide.away(true); vm.box.ads.left(); super.onStop() }
    override fun onResume() { super.onResume(); vm.resumed() }
    /** Vừa đi lấy key về: đợi cửa sổ được chọn rồi mới đọc, vì Android chặn đọc bộ nhớ tạm sớm hơn. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && vm.box.vault.waiting) vm.takeCopiedKey(clipText())
    }

    @Composable
    private fun BarIcons(light: Boolean) {
        val dark = hue.dark
        SideEffect {
            WindowCompat.getInsetsController(window, window.decorView).run { isAppearanceLightStatusBars = !light; isAppearanceLightNavigationBars = !dark }
        }
    }

    /** Người dùng miễn phí rời màn hình kết quả thì có thể thấy quảng cáo. Lịch hiện nằm ở AdRules. */
    @Composable
    private fun WithAds(u: Ui, back: () -> Unit, content: @Composable (() -> Unit) -> Unit) {
        val ads = AccessPolicy.showAds(u.grant)
        val leave = { vm.box.ads.afterResult(this@MainActivity, AccessPolicy.showAds(vm.box.billing.grant.value), back) }
        BackHandler(ads) { leave() }
        content(leave)
    }

    @Composable
    private fun Shell(u: Ui) {
        val nav = rememberNavController()
        // "lay-khoa" không phải màn hình: sang thẳng trang lấy khóa của Google, quay lại là app tự nhận.
        val go: (String) -> Unit = { if (it == "lay-khoa") vm.fetchKey() else if (it != STAY) nav.open(it) }
        val back: () -> Unit = { if (!nav.popBackStack()) nav.open("home") }
        val box = vm.box
        val offers by box.billing.offers.collectAsStateWithLifecycle()
        val state by box.billing.state.collectAsStateWithLifecycle()
        var afterAsk by remember { mutableStateOf<(() -> Unit)?>(null) }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if (ok) afterAsk?.invoke() else Toast.makeText(this, "Bật thông báo cho app trong Cài đặt máy để nhận nhắc học", Toast.LENGTH_LONG).show()
        }
        val entry = nav.currentBackStackEntryAsState().value
        val route = entry?.destination?.route
        val guide by vm.guide.ui.collectAsStateWithLifecycle()
        val bar = guide.on || guide.notice.isNotEmpty()
        var askMic by rememberSaveable { mutableStateOf(false) }
        val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if (ok) vm.startGuide() else Toast.makeText(this, "Trợ lý cần micro để nghe bạn nói. Bật micro cho app trong Cài đặt máy.", Toast.LENGTH_LONG).show()
        }
        LaunchedEffect(nav) { vm.open.collect { go(it) } }
        val known by box.billing.known.collectAsStateWithLifecycle()
        val adsOn = known && AccessPolicy.showAds(u.grant)
        LaunchedEffect(adsOn) { if (adsOn) box.ads.prepare(this@MainActivity) }
        val adsReady by box.ads.ready.collectAsStateWithLifecycle()
        val locked by vm.locked.collectAsStateWithLifecycle()
        locked?.let { f ->
            RewardAsk(f.name, box.ads, { box.ads.showReward(this@MainActivity) { ok -> vm.closeLocked(); if (ok) go(vm.run(f, earned = true)) } }, { vm.closeLocked(); go("pro") }, { vm.closeLocked() })
        }
        LaunchedEffect(entry) { if (route != null) vm.seen(route, entry.arguments?.getString(if (route.startsWith("make/")) "kind" else "id").orEmpty().takeIf { route.startsWith("tool/") || route.startsWith("make/") }.orEmpty()) }
        val talk: () -> Unit = {
            when {
                guide.on -> vm.guide.stop()
                box.vault.key.value == null -> vm.fetchKey()
                checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> vm.startGuide()
                else -> askMic = true
            }
        }
        if (askMic) GuideAsk({ askMic = false }) { askMic = false; mic.launch(Manifest.permission.RECORD_AUDIO) }
        // Đầu trang màu đậm thì biểu tượng giờ, pin phải sáng.
        BarIcons(light = hue.dark && !(route == "make/{kind}" && entry.arguments?.getString("kind") == "IMAGE" && !bar) || (!bar && (route == "pro" && u.grant == null || route == null || route == "live" || route == "read" || route == "group/{id}" || route in tabs.map { it.first } || (route == "make/{kind}" && entry.arguments?.getString("kind") != "IMAGE"))))
        Column(Modifier.fillMaxSize().background(hue.bg)) {
            if (bar) GuideBar(guide, { vm.guide.mute(it) }, { if (guide.on) vm.guide.stop() else vm.guide.dismiss() }) { vm.guide.dismiss(); go("key") }
            Box(Modifier.weight(1f).then(if (bar) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier)) {
            NavHost(nav, "home", Modifier.fillMaxSize(), enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) }) {
                composable("home") { HomeScreen(u, vm, go) }
                composable("make/{kind}") { MakeScreen(u, vm, Kind.entries.firstOrNull { k -> k.name == it.arguments?.getString("kind") } ?: Kind.IMAGE, go, back) }
                composable("live") { StudioScreen(u, vm, go, back) }
                composable("group/{id}") { ToolsScreen(u, vm, go, it.arguments?.getString("id").orEmpty(), back) }
                composable("read") { ReadScreen(vm, back) }
                composable("tools") { ToolsScreen(u, vm, go) }
                composable("tool/{id}") { ToolScreen(u, vm, it.arguments?.getString("id").orEmpty(), go, back) }
                composable("result") { WithAds(u, back) { leave -> ResultScreen(u, vm, go, leave) } }
                composable("gemini") { WithAds(u, back) { leave -> GeminiScreen(vm, go, leave) } }
                composable("plan") { PracticeScreen(u, vm, go) }
                composable("me") {
                    ProfileScreen(u, vm, go, { then ->
                        if (Reminder.allowed(this@MainActivity)) then()
                        else if (Build.VERSION.SDK_INT >= 33) { afterAsk = then; ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        else Toast.makeText(this@MainActivity, "Bật thông báo cho app trong Cài đặt máy trước", Toast.LENGTH_LONG).show()
                    }, if (box.ads.privacyOptionsNeeded) ({ box.ads.showPrivacyOptions(this@MainActivity) }) else null, box.billing::unlockForReview)
                }
                composable("key") { KeyScreen(vm, back) }
                composable("journal/{id}") { JournalScreen(u, it.arguments?.getString("id")?.toLongOrNull() ?: 0, vm, go, back) }
                composable("setup") { SetupScreen(u, false, { vm.saveProfile(it); back() }, back) }
                composable("info") { InfoScreen(u, { vm.saveProfile(it); back() }, back) }
                composable("pro") { ProScreen(u, offers, state, { box.billing.buy(this@MainActivity, it) }, { box.billing.queryOffers() }, go, back) { box.billing.clearState() } }
                composable("restore") { RestoreScreen(u, state, { box.billing.refresh(true) }, go) { box.billing.clearState(); back() } }
                composable("legal/{kind}") { LegalScreen(it.arguments?.getString("kind").orEmpty(), back) }
            }
            // Nội dung cuộn không chui xuống dưới giờ và pin.
            val top = when { bar -> null; route == "live" -> Job.LIVE.back; route == "make/{kind}" -> Job.entries.firstOrNull { it.name == entry?.arguments?.getString("kind") }?.back; route == "group/{id}" || route in tabs.map { it.first } -> hue.hero; else -> null }
            if (top != null) Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(top))
            }
            // Trang Cá nhân và các màn hình đang làm việc không có biểu ngữ.
            if (adsOn && adsReady && box.ads.units.banner.isNotBlank()) AdBanner(box.ads.units.banner, route in listOf("home", "tools", "plan"))
            if (route == null || route in tabs.map { it.first }) {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, minOf(d.fontScale, 1f))) { Tabs(route ?: "home", guide.on, talk, go) }
            }
        }
    }
}

private val tabs = listOf(Triple("home", "Tạo", "spark"), Triple("tools", "Công cụ", "bolt"), Triple("plan", "Lịch đăng", "calendar"), Triple("me", "Cá nhân", "person"))

private fun NavHostController.open(route: String) = navigate(route) {
    launchSingleTop = true
    if (tabs.any { it.first == route }) { popUpTo(graph.findStartDestination().id) { saveState = true }; restoreState = true }
}

@Composable
private fun Tabs(now: String, talking: Boolean, talk: () -> Unit, go: (String) -> Unit) = Column { Rule(); NavigationBar(containerColor = hue.card, tonalElevation = 0.dp) {
    val colors = NavigationBarItemDefaults.colors(selectedTextColor = hue.ink, unselectedTextColor = hue.muted, indicatorColor = hue.good)
    tabs.forEachIndexed { i, (id, label, icon) ->
        // Nút gọi trợ lý nằm chính giữa, không phải một màn hình.
        if (i == 2) NavigationBarItem(false, talk, { Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) { Box(Modifier.requiredSize(56.dp, 32.dp).clip(CircleShape).background(if (talking) Pink else Mango), contentAlignment = Alignment.Center) { Ico(if (talking) "close" else "mic", if (talking) Color.White else Night, box = 22.dp) } } }, label = { Text(if (talking) "Tắt" else "Trợ lý", style = type.labelSmall, maxLines = 1) }, colors = colors)
        val on = id == now
        NavigationBarItem(on, { go(id) }, { Ico(icon, if (on) hue.accent else hue.muted) }, label = { Text(label, style = type.labelSmall, maxLines = 1) }, colors = colors)
    }
} }
