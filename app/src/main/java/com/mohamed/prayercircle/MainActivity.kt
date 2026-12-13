package com.mohamed.prayercircle

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay

val Navy = Color(0xFF0A2463)
val NavyDeep = Color(0xFF06143A)
val Blue = Color(0xFF1D3C8F)
val Red = Color(0xFFE63946)
val Surface = Color(0xFFF4F6FB)
val Ink = Color(0xFF0F172A)
val Muted = Color(0xFF6B7A90)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.parseColor("#0A2463")
        window.navigationBarColor = android.graphics.Color.WHITE
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = true
        }
        setContent { AppRoot() }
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

fun appTypography(ff: FontFamily?): Typography {
    val b = Typography()
    if (ff == null) return b
    fun TextStyle.f() = copy(fontFamily = ff)
    return Typography(
        displayLarge = b.displayLarge.f(), displayMedium = b.displayMedium.f(), displaySmall = b.displaySmall.f(),
        headlineLarge = b.headlineLarge.f(), headlineMedium = b.headlineMedium.f(), headlineSmall = b.headlineSmall.f(),
        titleLarge = b.titleLarge.f(), titleMedium = b.titleMedium.f(), titleSmall = b.titleSmall.f(),
        bodyLarge = b.bodyLarge.f(), bodyMedium = b.bodyMedium.f(), bodySmall = b.bodySmall.f(),
        labelLarge = b.labelLarge.f(), labelMedium = b.labelMedium.f(), labelSmall = b.labelSmall.f()
    )
}

@Composable
fun AppRoot() {
    val ctx = LocalContext.current
    var arabicFont by remember { mutableStateOf(Prefs.arabicFont(ctx)) }
    var clockFont by remember { mutableStateOf(Prefs.clockFont(ctx)) }
    val ff = remember(arabicFont) { Fonts.arabicTf(ctx)?.let { FontFamily(androidx.compose.ui.text.font.Typeface(it)) } }
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Navy, secondary = Red, background = Color.White, surface = Color.White,
            onPrimary = Color.White, onSecondary = Color.White
        ),
        typography = appTypography(ff)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            AppBody(clockFont, arabicFont,
                onClockFont = { clockFont = it; Prefs.setClockFont(ctx, it); WidgetUpdater.updateAll(ctx) },
                onArabicFont = { arabicFont = it; Prefs.setArabicFont(ctx, it); WidgetUpdater.updateAll(ctx) })
        }
    }
}

@Composable
fun AppBody(clockFont: String, arabicFont: String, onClockFont: (String) -> Unit, onArabicFont: (String) -> Unit) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var city by remember { mutableIntStateOf(Prefs.city(ctx)) }
    var clockStyle by remember { mutableIntStateOf(Prefs.clockStyle(ctx)) }
    var accent by remember { mutableIntStateOf(Prefs.accent(ctx)) }
    val now = rememberNow()
    val stateTick = remember(city, now / 10_000L) { PrayerCalculator.compute(Cities.list.getOrElse(city) { Cities.list[0] }) }

    Scaffold(
        containerColor = Surface,
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                val items = listOf(
                    Triple("المواقيت", Icons.Filled.Schedule, 0),
                    Triple("الساعات", Icons.Filled.WatchLater, 1),
                    Triple("الخلفيات", Icons.Filled.Wallpaper, 2)
                )
                items.forEach { (label, icon, i) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(label, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal, fontSize = 12.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Red,
                            indicatorColor = Red,
                            unselectedIconColor = Navy.copy(alpha = 0.6f),
                            unselectedTextColor = Navy.copy(alpha = 0.6f)
                        )
                    )
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> PrayerScreen(stateTick, now, onCity = { city = it; Prefs.setCity(ctx, it); WidgetUpdater.updateAll(ctx) })
                1 -> ClocksScreen(now, clockStyle, accent, clockFont, arabicFont, onClockFont, onArabicFont,
                    onStyle = { clockStyle = it; Prefs.setClockStyle(ctx, it); WidgetUpdater.updateAll(ctx) },
                    onAccent = { accent = it; Prefs.setAccent(ctx, it); WidgetUpdater.updateAll(ctx) })
                else -> WallpaperScreen(now, stateTick, accent, clockFont + arabicFont, onAccent = { accent = it; Prefs.setAccent(ctx, it) })
            }
        }
    }
}
