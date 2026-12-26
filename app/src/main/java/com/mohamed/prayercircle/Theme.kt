package com.mohamed.prayercircle

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One set of colours for the whole app. White marks what matters; everything else stays quiet. */
val Bg = Color(0xFF101A3C)
val PanelSolid = Color(0xFF1B2650)
val OnBg = Color.White
val InkOn = Color(0xFF1A2347)
val Soft = Color(0xFFA9B2CE)
val Panel = Color(0x14FFFFFF)
val Hairline = Color(0x1FFFFFFF)

@OptIn(ExperimentalTextApi::class)
private fun buildAppFont(ctx: Context): FontFamily {
    fun f(w: Int) = Font("fonts/readexpro.ttf", ctx.assets, FontWeight(w),
        variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    return FontFamily(f(200), f(400), f(500))
}

private var appFontCache: FontFamily? = null
fun appFont(ctx: Context): FontFamily = appFontCache ?: buildAppFont(ctx.applicationContext).also { appFontCache = it }

private fun appTypography(ff: FontFamily): Typography {
    val b = Typography()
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
fun AppTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val typo = remember { appTypography(appFont(ctx)) }
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = OnBg, onPrimary = InkOn, secondary = OnBg, onSecondary = InkOn,
            background = Bg, onBackground = OnBg, surface = PanelSolid, onSurface = OnBg,
            surfaceVariant = PanelSolid, onSurfaceVariant = Soft, surfaceTint = PanelSolid, outline = Color(0x40FFFFFF)
        ),
        typography = typo
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalContentColor provides OnBg, content = content)
    }
}

/** The user's arabesque as two edge strips (half a rosette each) that fade towards the middle of the screen. */
class SideStrips(val left: ImageBitmap, val right: ImageBitmap)

@Composable
fun rememberSideStrips(): SideStrips? {
    val ctx = LocalContext.current
    val w = with(LocalDensity.current) { 66.dp.roundToPx() }
    return remember(w) {
        try {
            val src = ctx.assets.open("arabesque.png").use { BitmapFactory.decodeStream(it) }
            // The pattern repeats every 1120 px of its 1200 px height.
            val srcH = src.height * 1120 / 1200
            val h = Math.round(2f * w * 1120f / 1200f)
            fun strip(leftSide: Boolean): ImageBitmap {
                val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val c = Canvas(b)
                val half = src.width / 2
                val from = if (leftSide) Rect(half, 0, src.width, srcH) else Rect(0, 0, half, srcH)
                c.drawBitmap(src, from, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
                val solid = android.graphics.Color.BLACK
                val clear = android.graphics.Color.TRANSPARENT
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                    shader = if (leftSide) LinearGradient(w * 0.25f, 0f, w.toFloat(), 0f, solid, clear, Shader.TileMode.CLAMP)
                    else LinearGradient(w * 0.75f, 0f, 0f, 0f, solid, clear, Shader.TileMode.CLAMP)
                })
                return b.asImageBitmap()
            }
            SideStrips(strip(true), strip(false)).also { src.recycle() }
        } catch (e: Exception) { null }
    }
}

fun DrawScope.drawSideStrips(s: SideStrips?, top: Float, bottom: Float, alpha: Float) {
    if (s == null || bottom <= top) return
    clipRect(0f, top, size.width, bottom) {
        var y = 0f
        while (y < bottom) {
            if (y + s.left.height > top) {
                drawImage(s.left, Offset(0f, y), alpha = alpha)
                drawImage(s.right, Offset(size.width - s.right.width, y), alpha = alpha)
            }
            y += s.left.height
        }
    }
}

// ---------- shared pieces ----------

@Composable
fun ScreenTitle(t: String) {
    Text(t, fontSize = 26.sp, fontWeight = FontWeight.Medium, color = OnBg, modifier = Modifier.padding(top = 12.dp, bottom = 14.dp))
}

@Composable
fun SectionTitle(t: String) {
    Text(t, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = OnBg, modifier = Modifier.padding(bottom = 10.dp))
}

/** A settings line that opens in place. */
@Composable
fun ExpandRow(title: String, open: Boolean, onToggle: () -> Unit, value: @Composable RowScope.() -> Unit = {}, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onToggle() }, verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 16.sp, color = OnBg, modifier = Modifier.weight(1f))
            value()
            Spacer(Modifier.width(6.dp))
            Icon(if (open) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown, null, tint = Soft, modifier = Modifier.size(22.dp))
        }
        AnimatedVisibility(open) { Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) { content() } }
    }
}

@Composable
fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) OnBg else Panel).clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) { Text(label, color = if (on) InkOn else OnBg, fontSize = 13.sp, maxLines = 1) }
}

@Composable
fun appSlider(): SliderColors = SliderDefaults.colors(thumbColor = OnBg, activeTrackColor = OnBg, inactiveTrackColor = Color(0x33FFFFFF))

@Composable
fun appSwitch(): SwitchColors = SwitchDefaults.colors(
    checkedTrackColor = OnBg, checkedThumbColor = InkOn, checkedBorderColor = Color.Transparent,
    uncheckedTrackColor = Color(0x26FFFFFF), uncheckedThumbColor = Soft, uncheckedBorderColor = Color.Transparent
)
