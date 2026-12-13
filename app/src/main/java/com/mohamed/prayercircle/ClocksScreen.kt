package com.mohamed.prayercircle

import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

val accentChoices = listOf(
    0xFFE63946.toInt(), 0xFF1D3C8F.toInt(), 0xFF4FC3F7.toInt(), 0xFFFFC300.toInt(),
    0xFF2ECC71.toInt(), 0xFFFF7A00.toInt(), 0xFFB388FF.toInt(), 0xFFFFFFFF.toInt()
)

@Composable
fun ClockFace(styleId: Int, accent: Int, now: Long, modifier: Modifier, seconds: Boolean = true, primary: Int? = null) {
    val ctx = LocalContext.current
    Canvas(modifier) {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val look = ClockRenderer.Look(primary, accent, Fonts.clockTf(ctx), Fonts.arabicTf(ctx))
        drawIntoCanvas {
            ClockRenderer.draw(it.nativeCanvas, size.width / 2f, size.height / 2f, size.minDimension / 2f,
                styleId, look, cal, hands = true, seconds = seconds)
        }
    }
}

@Composable
fun FontPickers(accent: Int, clockFont: String, arabicFont: String, onClockFont: (String) -> Unit, onArabicFont: (String) -> Unit) {
    val ctx = LocalContext.current
    Text("فونت الأرقام", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Fonts.clock, key = { it.id }) { d ->
            val on = d.id == clockFont
            val fam = remember(d.id) { if (d.file == null) FontFamily.SansSerif else FontFamily(androidx.compose.ui.text.font.Typeface(Fonts.load(ctx, d))) }
            Column(
                Modifier.width(96.dp).clip(RoundedCornerShape(16.dp)).background(tileBrush(true))
                    .border(if (on) 3.dp else 0.dp, if (on) Red else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable { onClockFont(d.id) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row {
                    Text("05", fontFamily = fam, fontSize = 34.sp, color = Color.White, maxLines = 1)
                    Text("01", fontFamily = fam, fontSize = 34.sp, color = Color(accent), maxLines = 1)
                }
                Text(d.label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.85f), maxLines = 1)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Text("فونت الكلام العربي", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy)
    Spacer(Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Fonts.arabic, key = { it.id }) { d ->
            val on = d.id == arabicFont
            val fam = remember(d.id) { if (d.file == null) FontFamily.Default else FontFamily(androidx.compose.ui.text.font.Typeface(Fonts.load(ctx, d))) }
            Column(
                Modifier.width(104.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .border(if (on) 3.dp else 1.dp, if (on) Red else Navy.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .clickable { onArabicFont(d.id) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("الفجر", fontFamily = fam, fontSize = 22.sp, color = if (on) Red else Navy, maxLines = 1)
                Text("5:07 ص", fontFamily = fam, fontSize = 13.sp, color = Muted, maxLines = 1)
                Text(d.label, fontSize = 10.sp, color = Muted, maxLines = 1)
            }
        }
    }
}

fun tileBrush(dark: Boolean): Brush =
    if (dark) Brush.verticalGradient(listOf(Blue, NavyDeep)) else Brush.verticalGradient(listOf(Color(0xFFEFF3FA), Color(0xFFDCE3EF)))

@Composable
fun ClocksScreen(
    now: Long, selected: Int, accent: Int, clockFont: String, arabicFont: String,
    onClockFont: (String) -> Unit, onArabicFont: (String) -> Unit,
    onStyle: (Int) -> Unit, onAccent: (Int) -> Unit
) {
    val ctx = LocalContext.current
    var widgetBg by remember { mutableIntStateOf(Prefs.widgetBg(ctx)) }
    val sel = ClockRenderer.style(selected)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text("الساعات", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Navy)
                Text("اختار شكل الساعة واللون — بيتطبق على الودجت والخلفية", fontSize = 13.sp, color = Muted)
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier.fillMaxWidth().height(290.dp).clip(RoundedCornerShape(30.dp))
                        .background(tileBrush(true)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawIntoCanvas {
                            Backgrounds.drawStarPattern(it.nativeCanvas, size.width, size.height, size.width / 6f,
                                android.graphics.Color.argb(18, 255, 255, 255), 2f)
                        }
                    }
                    ClockFace(selected, accent, now, Modifier.size(240.dp))
                    Text(sel.name, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("لون العقرب / الدقايق", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    accentChoices.forEach { col ->
                        val on = col == accent
                        Box(
                            Modifier.size(if (on) 36.dp else 30.dp).clip(CircleShape).background(Color(col))
                                .border(if (on) 3.dp else 1.dp, if (on) Navy else Color(0x33000000), CircleShape)
                                .clickable { onAccent(col) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (on) Icon(Icons.Filled.Check, null, tint = if (col == 0xFFFFFFFF.toInt()) Navy else Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                FontPickers(accent, clockFont, arabicFont, onClockFont, onArabicFont)
                Spacer(Modifier.height(16.dp))
                Text("الأشكال", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy)
            }
        }

        gridItems(ClockRenderer.styles, key = { it.id }) { st ->
            val on = st.id == selected
            Column(
                Modifier.clip(RoundedCornerShape(24.dp))
                    .background(tileBrush(st.dark))
                    .border(if (on) 3.dp else 0.dp, if (on) Red else Color.Transparent, RoundedCornerShape(24.dp))
                    .clickable { onStyle(st.id) }
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    ClockFace(st.id, accent, now, Modifier.fillMaxWidth().aspectRatio(1f))
                    if (on) Box(
                        Modifier.size(24.dp).clip(CircleShape).background(Red), contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                }
                Spacer(Modifier.height(6.dp))
                Text(st.name, color = if (st.dark) Color.White else Navy, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(6.dp))
                Text("خلفية الودجت الرقمي", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("كحلي", "زجاجي", "أبيض", "أحمر").forEachIndexed { i, label ->
                        val on = widgetBg == i
                        Box(
                            Modifier.clip(RoundedCornerShape(50))
                                .background(if (on) Navy else Color.White)
                                .border(1.dp, Navy.copy(alpha = 0.2f), RoundedCornerShape(50))
                                .clickable { widgetBg = i; Prefs.setWidgetBg(ctx, i); WidgetUpdater.updateAll(ctx) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) { Text(label, color = if (on) Color.White else Navy, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (!WidgetUpdater.requestPin(ctx, AnalogWidgetProvider::class.java))
                            Toast.makeText(ctx, "أضف ودجت «ساعة عقارب» من قائمة الودجت", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Red)
                ) {
                    Icon(Icons.Filled.WatchLater, null); Spacer(Modifier.width(8.dp))
                    Text("إضافة ودجت ساعة عقارب", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        if (!WidgetUpdater.requestPin(ctx, ClockWidgetProvider::class.java))
                            Toast.makeText(ctx, "أضف ودجت «ساعة رقمية» من قائمة الودجت", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Filled.Schedule, null, tint = Navy); Spacer(Modifier.width(8.dp))
                    Text("إضافة ودجت ساعة رقمية", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Navy)
                }
                if (sel.digital) {
                    Spacer(Modifier.height(8.dp))
                    Text("ملحوظة: ودجت العقارب بياخد الشكل «كحلي فاخر» لما تختار شكل رقمي، والودجت الرقمي بياخد الفونت اللي اخترته.",
                        fontSize = 12.sp, color = Muted)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
