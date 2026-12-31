package com.ngoquocchung.aikinhdoanhbanhang

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.util.Consumer
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import com.ngoquocchung.aikinhdoanhbanhang.core.AccessPolicy
import com.ngoquocchung.aikinhdoanhbanhang.core.Plans
import com.ngoquocchung.aikinhdoanhbanhang.ui.AcademyScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.AcademyTheme
import com.ngoquocchung.aikinhdoanhbanhang.ui.BuilderScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.CourseScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.DoneScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.GeminiScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.HomeScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.KeyScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.Ico
import com.ngoquocchung.aikinhdoanhbanhang.ui.JournalScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.LegalScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.LessonScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.MainViewModel
import com.ngoquocchung.aikinhdoanhbanhang.ui.PracticeScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.ProScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.ProfileScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.PromptDetail
import com.ngoquocchung.aikinhdoanhbanhang.ui.PromptScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.RestoreScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.Rule
import com.ngoquocchung.aikinhdoanhbanhang.ui.SetupScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.StudioScreen
import com.ngoquocchung.aikinhdoanhbanhang.ui.Ui
import com.ngoquocchung.aikinhdoanhbanhang.ui.hue
import com.ngoquocchung.aikinhdoanhbanhang.ui.type
import com.ngoquocchung.aikinhdoanhbanhang.work.Reminder

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val u by vm.ui.collectAsStateWithLifecycle()
            AcademyTheme(u.settings.theme) {
                when {
                    !u.ready -> Box(Modifier.fillMaxSize().background(hue.bg), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    !u.profile.onboarded -> { BarIcons(light = hue.dark); SetupScreen(u, true, { vm.finishOnboarding(it) }, {}) }
                    else -> Shell(u)
                }
            }
        }
    }
    override fun onResume() { super.onResume(); vm.resumed() }

    @Composable
    private fun BarIcons(light: Boolean) {
        val dark = hue.dark
        SideEffect {
            WindowCompat.getInsetsController(window, window.decorView).run { isAppearanceLightStatusBars = !light; isAppearanceLightNavigationBars = !dark }
        }
    }

    @Composable
    private fun Shell(u: Ui) {
        val nav = rememberNavController()
        val go: (String) -> Unit = { nav.open(it) }
        val back: () -> Unit = { if (!nav.popBackStack()) nav.open("home") }
        // App đang mở mà bấm đường dẫn bài học thì Android gửi vào onNewIntent.
        DisposableEffect(nav) {
            val onLink = Consumer<Intent> { nav.handleDeepLink(it) }
            addOnNewIntentListener(onLink)
            onDispose { removeOnNewIntentListener(onLink) }
        }
        val box = vm.box
        val load by vm.lesson.collectAsStateWithLifecycle()
        val offers by box.billing.offers.collectAsStateWithLifecycle()
        val state by box.billing.state.collectAsStateWithLifecycle()
        var afterAsk by remember { mutableStateOf<(() -> Unit)?>(null) }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
            if (ok) afterAsk?.invoke() else Toast.makeText(this, "Bật thông báo cho app trong Cài đặt máy để nhận nhắc học", Toast.LENGTH_LONG).show()
        }
        val route = nav.currentBackStackEntryAsState().value?.destination?.route
        // Đầu trang màu đậm thì biểu tượng giờ, pin phải sáng.
        BarIcons(light = hue.dark || route == "done/{id}" || (route == "pro" && u.grant == null))
        Column(Modifier.fillMaxSize().background(hue.bg)) {
            Box(Modifier.weight(1f)) {
            NavHost(nav, "home", Modifier.fillMaxSize(), enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) }) {
                composable("home") { HomeScreen(u, vm, offers.firstOrNull { it.planId == Plans.MONTHLY }?.price ?: Plans.vnd(Plans.list.first().vnd), go) }
                composable("academy") { AcademyScreen(u, go) }
                composable("prompts") { PromptScreen(u, vm, go) }
                composable("practice") { PracticeScreen(u, vm, go) }
                composable("me") {
                    ProfileScreen(u, vm, go, { then ->
                        if (Reminder.allowed(this@MainActivity)) then()
                        else if (Build.VERSION.SDK_INT >= 33) { afterAsk = then; ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        else Toast.makeText(this@MainActivity, "Bật thông báo cho app trong Cài đặt máy trước", Toast.LENGTH_LONG).show()
                    }, if (box.ads.privacyOptionsNeeded) ({ box.ads.showPrivacyOptions(this@MainActivity) }) else null, box.billing::unlockForReview)
                }
                composable("course/{id}") { CourseScreen(u, it.arguments?.getString("id").orEmpty(), go, back) }
                // Mở bằng deep link vẫn đi qua openLesson, nơi kiểm tra quyền.
                composable("lesson/{id}", deepLinks = listOf(navDeepLink { uriPattern = "aikinhdoanhbanhang://lesson/{id}" })) { e ->
                    val id = e.arguments?.getString("id").orEmpty()
                    LaunchedEffect(id) { if (AccessPolicy.showAds(u.grant)) box.ads.prepare(this@MainActivity) }
                    LessonScreen(u, vm, id, load, go, back) { l ->
                        vm.finishLesson(l.id) {
                            // Sau bài 5 là màn hình tổng kết và PRO, nên không chèn quảng cáo.
                            box.ads.afterLesson(this@MainActivity, AccessPolicy.showAds(box.billing.grant.value) && l.id != "nm05") {
                                nav.navigate("done/${l.id}") { popUpTo("lesson/{id}") { inclusive = true } }
                            }
                        }
                    }
                }
                composable("done/{id}") { DoneScreen(u, it.arguments?.getString("id").orEmpty(), go) { nav.open("home") } }
                composable("prompt/{id}") { PromptDetail(u, vm, it.arguments?.getString("id").orEmpty(), go, back) }
                composable("builder") { BuilderScreen(u, vm, go, back) }
                composable("gemini") { GeminiScreen(vm, go, back) }
                composable("studio") { StudioScreen(u, vm, go, back) }
                composable("key") { KeyScreen(vm, back) }
                composable("journal/{id}") { JournalScreen(u, it.arguments?.getString("id")?.toLongOrNull() ?: 0, vm, back) }
                composable("setup") { SetupScreen(u, false, { vm.saveProfile(it); back() }, back) }
                composable("pro") { ProScreen(u, offers, state, { box.billing.buy(this@MainActivity, it) }, { box.billing.queryOffers() }, go, back) { box.billing.clearState() } }
                composable("restore") { RestoreScreen(u, state, { box.billing.refresh(true) }, go) { box.billing.clearState(); back() } }
                composable("legal/{kind}") { LegalScreen(it.arguments?.getString("kind").orEmpty(), back) }
            }
            // Nội dung cuộn không chui xuống dưới giờ và pin.
            if (route in tabs.map { it.first }) Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(hue.bg))
            }
            if (route == null || route in tabs.map { it.first }) {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, minOf(d.fontScale, 1f))) { Tabs(route ?: "home", go) }
            }
        }
    }
}

private val tabs = listOf(Triple("home", "Trang chủ", "home"), Triple("academy", "Học viện", "book"), Triple("prompts", "Kho Prompt", "receipt"), Triple("practice", "Thực hành", "pen"), Triple("me", "Cá nhân", "person"))

private fun NavHostController.open(route: String) = navigate(route) {
    launchSingleTop = true
    if (tabs.any { it.first == route }) { popUpTo(graph.findStartDestination().id) { saveState = true }; restoreState = true }
}

@Composable
private fun Tabs(now: String, go: (String) -> Unit) = Column { Rule(); NavigationBar(containerColor = hue.card, tonalElevation = 0.dp) {
    val colors = NavigationBarItemDefaults.colors(selectedTextColor = hue.ink, unselectedTextColor = hue.muted, indicatorColor = hue.good)
    tabs.forEach { (id, label, icon) ->
        val on = id == now
        NavigationBarItem(on, { go(id) }, { Ico(icon, if (on) hue.accent else hue.muted) }, label = { Text(label, style = type.labelSmall, maxLines = 1) }, colors = colors)
    }
} }
