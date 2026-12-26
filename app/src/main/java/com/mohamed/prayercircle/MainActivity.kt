package com.mohamed.prayercircle

import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(0xFF101A3C.toInt()))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        setContent { AppTheme { AppBody(intent?.getIntExtra("tab", 0) ?: 0) } }
    }

    override fun onPause() {
        super.onPause()
        WidgetUpdater.updateAll(this)
    }
}

@Composable
fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000L - now % 1000L + 5L)
        }
    }
    return now
}

val NAV_HEIGHT = 66.dp

@Composable
fun AppBody(startTab: Int) {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(startTab.coerceIn(0, 3)) }
    var city by remember { mutableIntStateOf(Prefs.city(ctx)) }
    var clockStyle by remember { mutableIntStateOf(Prefs.clockStyle(ctx)) }
    var accent by remember { mutableIntStateOf(Prefs.accent(ctx)) }
    var arabicFont by remember { mutableStateOf(Prefs.arabicFont(ctx)) }
    var clockFont by remember { mutableStateOf(Prefs.clockFont(ctx)) }
    val now = rememberNow()
    val state = remember(city, now / 10_000L) { PrayerCalculator.compute(Cities.list.getOrElse(city) { Cities.list[0] }) }
    val strips = rememberSideStrips()
    BackHandler(tab != 0) { tab = 0 }

    Box(Modifier.fillMaxSize()) {
        if (tab == 0) {
            PrayerScreen(state, now, strips, onCity = { city = it; Prefs.setCity(ctx, it); FajrAlarm.schedule(ctx); WidgetUpdater.updateAll(ctx) })
        } else {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Bg)
                drawSideStrips(strips, 0f, size.height, 0.11f)
            }
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        1 -> WidgetsScreen(state, now)
                        2 -> ClocksScreen(now, clockStyle, accent, clockFont, arabicFont,
                            onClockFont = { clockFont = it; Prefs.setClockFont(ctx, it); WidgetUpdater.updateAll(ctx) },
                            onArabicFont = { arabicFont = it; Prefs.setArabicFont(ctx, it); WidgetUpdater.updateAll(ctx) },
                            onStyle = { clockStyle = it; Prefs.setClockStyle(ctx, it); WidgetUpdater.updateAll(ctx) },
                            onAccent = { accent = it; Prefs.setAccent(ctx, it); WidgetUpdater.updateAll(ctx) })
                        else -> WallpaperScreen(now, state, accent, clockFont + arabicFont, onAccent = { accent = it; Prefs.setAccent(ctx, it) })
                    }
                }
                Spacer(Modifier.height(NAV_HEIGHT))
            }
        }
        NavBar(tab, Modifier.align(Alignment.BottomCenter)) { tab = it }
    }
}

@Composable
private fun NavBar(tab: Int, modifier: Modifier, onTab: (Int) -> Unit) {
    val items = listOf(
        "المواقيت" to Icons.Outlined.Schedule, "الودجت" to Icons.Outlined.GridView,
        "الساعات" to Icons.Outlined.Watch, "الخلفيات" to Icons.Outlined.Image
    )
    Row(modifier.fillMaxWidth().navigationBarsPadding().height(NAV_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { i, (label, icon) ->
            val c = if (tab == i) OnBg else Soft
            Column(
                Modifier.weight(1f).height(NAV_HEIGHT).selectable(tab == i, role = Role.Tab) { onTab(i) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
            ) {
                Icon(icon, null, tint = c, modifier = Modifier.size(24.dp))
                Spacer(Modifier.height(3.dp))
                Text(label, color = c, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}
