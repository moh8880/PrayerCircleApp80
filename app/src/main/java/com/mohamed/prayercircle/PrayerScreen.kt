package com.mohamed.prayercircle

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.border
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness5
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

private val prayerIcons: List<ImageVector> = listOf(
    Icons.Filled.WbTwilight, Icons.Filled.WbSunny, Icons.Filled.LightMode,
    Icons.Filled.Brightness5, Icons.Filled.Brightness4, Icons.Filled.NightsStay
)

@Composable
fun PrayerScreen(state: PrayerUiState, now: Long, onCity: (Int) -> Unit) {
    val ctx = LocalContext.current
    var pick by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        // ---------- header ----------
        Box(
            Modifier.fillMaxWidth().height(250.dp)
                .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
                .background(Brush.verticalGradient(listOf(Blue, Navy, NavyDeep)))
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawIntoCanvas {
                    Backgrounds.drawStarPattern(it.nativeCanvas, size.width, size.height, size.width / 5f,
                        android.graphics.Color.argb(26, 255, 255, 255), 2f)
                    Backgrounds.crescent(it.nativeCanvas, size.width * 0.12f, size.height * 0.26f, size.width * 0.06f,
                        android.graphics.Color.argb(230, 255, 255, 255))
                }
                drawCircle(Red.copy(alpha = 0.22f), radius = size.width * 0.5f, center = Offset(size.width, size.height))
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("مواقيت الصلاة", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.weight(1f))
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.14f))
                            .clickable { pick = true }.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.LocationOn, null, tint = Red, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(state.city.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Icon(Icons.Filled.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(DateText.gregorian(now), color = Color.White.copy(alpha = 0.92f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(DateText.hijri(now), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
            }
        }

        // ---------- countdown ring card ----------
        Card(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).offset(y = (-96).dp),
            shape = RoundedCornerShape(30.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Box(Modifier.fillMaxWidth().padding(vertical = 22.dp), contentAlignment = Alignment.Center) {
                val prog = state.progress(now)
                Canvas(Modifier.size(250.dp)) {
                    val sw = 16.dp.toPx()
                    val r = size.minDimension / 2f - sw
                    val tl = Offset(center.x - r, center.y - r)
                    // tick marks
                    for (i in 0 until 60) {
                        val a = Math.toRadians(i * 6.0 - 90.0)
                        val o = r - sw * 1.1f
                        val l = if (i % 5 == 0) sw * 0.7f else sw * 0.35f
                        drawLine(
                            Navy.copy(alpha = if (i % 5 == 0) 0.35f else 0.15f),
                            Offset(center.x + (cos(a) * o).toFloat(), center.y + (sin(a) * o).toFloat()),
                            Offset(center.x + (cos(a) * (o - l)).toFloat(), center.y + (sin(a) * (o - l)).toFloat()),
                            strokeWidth = if (i % 5 == 0) 2.5f else 1.5f, cap = StrokeCap.Round
                        )
                    }
                    drawCircle(Navy.copy(alpha = 0.08f), radius = r, style = Stroke(sw))
                    drawArc(
                        Color(0xFF2F6FED), -90f, (360f * prog).coerceAtLeast(2f), false, tl, Size(r * 2, r * 2),
                        style = Stroke(sw, cap = StrokeCap.Round)
                    )
                    val a = Math.toRadians(-90.0 + 360.0 * prog)
                    val d = Offset(center.x + (cos(a) * r).toFloat(), center.y + (sin(a) * r).toFloat())
                    drawCircle(Red, radius = sw * 0.8f, center = d)
                    drawCircle(Color.White, radius = sw * 0.32f, center = d)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الصلاة القادمة", color = Muted, fontSize = 13.sp)
                    Text(state.nextName, color = Red, fontSize = 28.sp, fontWeight = FontWeight.Black)
                    Text(
                        PrayerCalculator.formatRemaining(state.remainingMs(now), true),
                        color = Navy, fontSize = 40.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.SansSerif
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(Red.copy(alpha = 0.1f))
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Text("الأذان ${state.nextLabel}", color = Red, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        // ---------- prayer list ----------
        Column(Modifier.offset(y = (-80).dp).padding(horizontal = 18.dp)) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    state.items.forEachIndexed { i, item ->
                        PrayerRow(item, prayerIcons[i], isNext = i == state.nextIndex, passed = item.time.time < now && i != state.nextIndex)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            FajrAlarmCard(now)
            Spacer(Modifier.height(18.dp))
            Text("أشكال ودجت الصلاة", fontSize = 17.sp, fontWeight = FontWeight.Black, color = Navy)
            Text("دوس «إضافة» عشان تحطه على الشاشة الرئيسية", fontSize = 12.sp, color = Muted)
            Spacer(Modifier.height(10.dp))
            var wKey by remember { mutableStateOf(Prefs.widgetKey(ctx)) }
            WidgetStyleControls { wKey = Prefs.widgetKey(ctx) }
            Spacer(Modifier.height(12.dp))
            val thumbs = remember(state.nextMillis, now / 60_000L, wKey, Prefs.widgetKey(ctx)) {
                WidgetArt.shapes.map { WidgetArt.render(ctx, it.id, state, 420) }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(WidgetArt.shapes) { i, shape ->
                    Column(
                        Modifier.width(if (shape.wide) 260.dp else 180.dp).clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF7D8FB3), Color(0xFFB37D8F))))
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.height(150.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Image(thumbs[i].asImageBitmap(), null, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(shape.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                if (!WidgetUpdater.requestPin(ctx, shape.provider))
                                    Toast.makeText(ctx, "أضفه من قائمة الودجت في الشاشة الرئيسية", Toast.LENGTH_LONG).show()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Red),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.AddToHomeScreen, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (pick) {
        AlertDialog(
            onDismissRequest = { pick = false },
            confirmButton = { TextButton(onClick = { pick = false }) { Text("إغلاق", color = Navy) } },
            title = { Text("اختر المدينة", fontWeight = FontWeight.Bold, color = Navy) },
            text = {
                LazyColumn(Modifier.heightIn(max = 440.dp)) {
                    itemsIndexed(Cities.list) { i, c ->
                        val sel = c.name == state.city.name
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(if (sel) Red.copy(alpha = 0.1f) else Color.Transparent)
                                .clickable { onCity(i); pick = false }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.LocationOn, null, tint = if (sel) Red else Navy.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(c.name, color = if (sel) Red else Ink, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, fontSize = 16.sp)
                        }
                    }
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
private fun PrayerRow(item: PrayerItem, icon: ImageVector, isNext: Boolean, passed: Boolean) {
    val bg = if (isNext) Brush.horizontalGradient(listOf(Red, Color(0xFFC1121F))) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    val fg = when {
        isNext -> Color.White
        passed -> Navy.copy(alpha = 0.45f)
        else -> Navy
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp)).background(bg)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape)
                    .background(if (isNext) Color.White.copy(alpha = 0.2f) else Navy.copy(alpha = 0.07f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = if (isNext) Color.White else if (passed) Navy.copy(alpha = 0.4f) else Red, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(item.name, color = fg, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            if (isNext) {
                Spacer(Modifier.width(8.dp))
                Box(Modifier.clip(RoundedCornerShape(50)).background(Color.White).padding(horizontal = 8.dp, vertical = 2.dp)) {
                    Text("القادمة", color = Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(item.clock, color = fg, fontSize = 19.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.SansSerif)
            Spacer(Modifier.width(4.dp))
            Text(item.ampm, color = fg.copy(alpha = 0.75f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Suppress("unused")
private fun Color.argb() = this.toArgb()


@Composable
fun WidgetStyleControls(onChange: () -> Unit) {
    val ctx = LocalContext.current
    var color by remember { mutableStateOf(Prefs.wBgColor(ctx)) }
    var alpha by remember { mutableStateOf(Prefs.wBgAlpha(ctx)) }
    var pattern by remember { mutableStateOf(Prefs.wPattern(ctx)) }
    var nextCol by remember { mutableStateOf(Prefs.wNextColor(ctx)) }
    var progCol by remember { mutableStateOf(Prefs.wProgColor(ctx)) }
    var job by remember { mutableStateOf(0) }
    fun changed() { onChange(); job++; WidgetUpdater.updateAll(ctx) }
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("لون خلفية الودجت", fontWeight = FontWeight.Bold, color = Navy, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WidgetArt.bgChoices) { col ->
                    val on = col == color
                    Box(
                        Modifier.size(if (on) 36.dp else 30.dp).clip(CircleShape).background(Color(col))
                            .border(if (on) 3.dp else 1.dp, if (on) Red else Color(0x33000000), CircleShape)
                            .clickable { color = col; Prefs.setWBgColor(ctx, col); changed() }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("الشفافية: ${(100 - alpha * 100).toInt()}%", fontWeight = FontWeight.Bold, color = Navy, fontSize = 13.sp)
            Slider(
                value = 1f - alpha, valueRange = 0f..0.9f,
                onValueChange = { alpha = 1f - it }, onValueChangeFinished = { Prefs.setWBgAlpha(ctx, alpha); changed() },
                colors = SliderDefaults.colors(thumbColor = Red, activeTrackColor = Red, inactiveTrackColor = Navy.copy(alpha = 0.15f))
            )
            Text("وضوح الزخرفة", fontWeight = FontWeight.Bold, color = Navy, fontSize = 13.sp)
            Slider(
                value = pattern, valueRange = 0f..0.45f,
                onValueChange = { pattern = it }, onValueChangeFinished = { Prefs.setWPattern(ctx, pattern); changed() },
                colors = SliderDefaults.colors(thumbColor = Red, activeTrackColor = Red, inactiveTrackColor = Navy.copy(alpha = 0.15f))
            )
            Spacer(Modifier.height(6.dp))
            Text("لون الصلاة الجاية", fontWeight = FontWeight.Bold, color = Navy, fontSize = 13.sp)
            AccentRow(nextCol) { nextCol = it; Prefs.setWNextColor(ctx, it); changed() }
            Spacer(Modifier.height(8.dp))
            Text("لون الوقت اللي عدّى", fontWeight = FontWeight.Bold, color = Navy, fontSize = 13.sp)
            AccentRow(progCol) { progCol = it; Prefs.setWProgColor(ctx, it); changed() }
            Spacer(Modifier.height(8.dp))
            Text("الويدجت الرقمي يقلب أحمر قبل الصلاة بـ", fontWeight = FontWeight.Bold, color = Navy, fontSize = 13.sp)
            var warnMin by remember { mutableStateOf(Prefs.warnMin(ctx)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                listOf(5, 10, 15, 20, 30).forEach { m ->
                    val on = m == warnMin
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(if (on) Red else Navy.copy(alpha = 0.08f))
                            .clickable { warnMin = m; Prefs.setWarnMin(ctx, m); changed() }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) { Text("$m د", color = if (on) Color.White else Navy, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("فونت الكلام والأرقام بيتغير من تاب «الساعات».", fontSize = 12.sp, color = Muted)
        }
    }
}


val widgetAccents = listOf(
    0xFFE63946.toInt(), 0xFFFF7A00.toInt(), 0xFFFFC300.toInt(), 0xFFD4AF37.toInt(), 0xFF2ECC71.toInt(), 0xFF00B894.toInt(),
    0xFF00BCD4.toInt(), 0xFF2F6FED.toInt(), 0xFF1E4FC2.toInt(), 0xFF6C5CE7.toInt(), 0xFFB388FF.toInt(), 0xFFFF4081.toInt(),
    0xFF8D6E63.toInt(), 0xFFFFFFFF.toInt()
)

@Composable
fun AccentRow(selected: Int, onPick: (Int) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
        items(widgetAccents) { col ->
            val on = col == selected
            Box(
                Modifier.size(if (on) 34.dp else 28.dp).clip(CircleShape).background(Color(col))
                    .border(if (on) 3.dp else 1.dp, if (on) Navy else Color(0x33000000), CircleShape)
                    .clickable { onPick(col) }
            )
        }
    }
}
