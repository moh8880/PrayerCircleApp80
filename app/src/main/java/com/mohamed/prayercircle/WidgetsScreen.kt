package com.mohamed.prayercircle

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shapes 6 and 8 carry a full table, so they need the whole row too. */
private fun fullRow(s: WidgetArt.Shape) = s.wide || s.id == 6 || s.id == 8

/** Wide shapes take a full row, square ones sit in pairs. */
private val widgetOrder = listOf(5, 3, 0, 6, 1, 2, 7, 4, 10, 8, 9, 11, 12, 13)

@Composable
fun WidgetsScreen(state: PrayerUiState, now: Long) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var key by remember { mutableStateOf(Prefs.widgetKey(ctx)) }
    val shapes = remember { widgetOrder.map { id -> WidgetArt.shapes.first { it.id == id } } }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                ScreenTitle("الودجت")
                ExpandRow("الألوان والشفافية", open, { open = !open }) { WidgetStyleControls { key = Prefs.widgetKey(ctx) } }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
            }
        }
        gridItems(shapes, key = { it.id }, span = { GridItemSpan(if (fullRow(it)) maxLineSpan else 1) }) { shape ->
            val img = remember(state.nextMillis, now / 60_000L, key) {
                WidgetArt.render(ctx, shape.id, state, if (fullRow(shape)) 900 else 480).asImageBitmap()
            }
            Column {
                Image(img, shape.name, modifier = Modifier.fillMaxWidth().aspectRatio(shape.wU / shape.hU))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(shape.name, color = OnBg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Chip("إضافة", false) {
                        if (!WidgetUpdater.requestPin(ctx, shape.provider))
                            Toast.makeText(ctx, "أضفه من قائمة الودجت في الشاشة الرئيسية", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
}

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
    Column {
        Column {
            Text("لون خلفية الودجت", color = OnBg, fontSize = 14.sp)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WidgetArt.bgChoices) { col ->
                    val on = col == color
                    Box(
                        Modifier.size(if (on) 36.dp else 30.dp).clip(CircleShape).background(Color(col))
                            .border(if (on) 3.dp else 1.dp, if (on) OnBg else Color(0x40FFFFFF), CircleShape)
                            .clickable { color = col; Prefs.setWBgColor(ctx, col); changed() }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("الشفافية: ${(100 - alpha * 100).toInt()}%", color = OnBg, fontSize = 13.sp)
            Slider(
                value = 1f - alpha, valueRange = 0f..0.9f,
                onValueChange = { alpha = 1f - it }, onValueChangeFinished = { Prefs.setWBgAlpha(ctx, alpha); changed() },
                colors = appSlider()
            )
            Text("وضوح الزخرفة", color = OnBg, fontSize = 13.sp)
            Slider(
                value = pattern, valueRange = 0f..0.45f,
                onValueChange = { pattern = it }, onValueChangeFinished = { Prefs.setWPattern(ctx, pattern); changed() },
                colors = appSlider()
            )
            Spacer(Modifier.height(6.dp))
            Text("لون الصلاة الجاية", color = OnBg, fontSize = 13.sp)
            AccentRow(nextCol) { nextCol = it; Prefs.setWNextColor(ctx, it); changed() }
            Spacer(Modifier.height(8.dp))
            Text("لون الوقت اللي عدّى", color = OnBg, fontSize = 13.sp)
            AccentRow(progCol) { progCol = it; Prefs.setWProgColor(ctx, it); changed() }
            Spacer(Modifier.height(8.dp))
            Text("الويدجت الرقمي يقلب أحمر قبل الصلاة بـ", color = OnBg, fontSize = 13.sp)
            var warnMin by remember { mutableStateOf(Prefs.warnMin(ctx)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                listOf(5, 10, 15, 20, 30).forEach { m ->
                    Chip("$m د", m == warnMin) { warnMin = m; Prefs.setWarnMin(ctx, m); changed() }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("فونت الكلام والأرقام بيتغير من تاب «الساعات».", fontSize = 12.sp, color = Soft)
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
                    .border(if (on) 3.dp else 1.dp, if (on) OnBg else Color(0x40FFFFFF), CircleShape)
                    .clickable { onPick(col) }
            )
        }
    }
}
