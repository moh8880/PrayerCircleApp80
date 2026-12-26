package com.mohamed.prayercircle

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
private fun ClockFontPicker(accent: Int, clockFont: String, onClockFont: (String) -> Unit) {
    val ctx = LocalContext.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Fonts.clock, key = { it.id }) { d ->
            val on = d.id == clockFont
            val fam = remember(d.id) { if (d.file == null) FontFamily.SansSerif else FontFamily(androidx.compose.ui.text.font.Typeface(Fonts.load(ctx, d))) }
            Column(
                Modifier.width(96.dp).clip(RoundedCornerShape(16.dp)).background(Panel)
                    .border(if (on) 2.dp else 0.dp, if (on) OnBg else Color.Transparent, RoundedCornerShape(16.dp))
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
}

@Composable
private fun ArabicFontPicker(arabicFont: String, onArabicFont: (String) -> Unit) {
    val ctx = LocalContext.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Fonts.arabic, key = { it.id }) { d ->
            val on = d.id == arabicFont
            val fam = remember(d.id) { if (d.file == null) FontFamily.Default else FontFamily(androidx.compose.ui.text.font.Typeface(Fonts.load(ctx, d))) }
            Column(
                Modifier.width(104.dp).clip(RoundedCornerShape(16.dp)).background(Panel)
                    .border(if (on) 2.dp else 1.dp, if (on) OnBg else Color.Transparent, RoundedCornerShape(16.dp))
                    .clickable { onArabicFont(d.id) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("الفجر", fontFamily = fam, fontSize = 22.sp, color = OnBg, maxLines = 1)
                Text("5:07 ص", fontFamily = fam, fontSize = 13.sp, color = Soft, maxLines = 1)
                Text(d.label, fontSize = 10.sp, color = Soft, maxLines = 1)
            }
        }
    }
}


@Composable
private fun Dot(c: Int) = Box(Modifier.size(20.dp).clip(CircleShape).background(Color(c)).border(1.dp, Color(0x40FFFFFF), CircleShape))

@Composable
fun ClocksScreen(
    now: Long, selected: Int, accent: Int, clockFont: String, arabicFont: String,
    onClockFont: (String) -> Unit, onArabicFont: (String) -> Unit,
    onStyle: (Int) -> Unit, onAccent: (Int) -> Unit
) {
    val ctx = LocalContext.current
    var hourCol by remember { mutableIntStateOf(Prefs.hourColor(ctx)) }
    var open by remember { mutableIntStateOf(-1) }
    fun toggle(i: Int) { open = if (open == i) -1 else i }
    val sel = ClockRenderer.style(selected)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        ScreenTitle("الساعات")
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ClockFace(selected, accent, now, Modifier.size(244.dp), primary = hourCol.takeIf { it != 0 })
        }
        Spacer(Modifier.height(24.dp))
        SectionTitle("شكل الساعة")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(ClockRenderer.styles, key = { it.id }) { st ->
                val on = st.id == selected
                Column(Modifier.width(92.dp).clickable { onStyle(st.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(92.dp).clip(RoundedCornerShape(20.dp)).background(Panel)
                            .border(if (on) 2.dp else 0.dp, if (on) OnBg else Color.Transparent, RoundedCornerShape(20.dp)).padding(9.dp)
                    ) { ClockFace(st.id, accent, now, Modifier.fillMaxSize(), seconds = false, primary = hourCol.takeIf { it != 0 }) }
                    Text(st.name, color = if (on) OnBg else Soft, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        ExpandRow("فونت الأرقام", open == 0, { toggle(0) }, { Text(Fonts.clockDef(clockFont).label, color = Soft, fontSize = 14.sp) }) {
            ClockFontPicker(accent, clockFont, onClockFont)
        }
        ExpandRow("فونت كلام الودجت", open == 1, { toggle(1) }, { Text(Fonts.arabicDef(arabicFont).label, color = Soft, fontSize = 14.sp) }) {
            ArabicFontPicker(arabicFont, onArabicFont)
        }
        ExpandRow("لون الساعات", open == 2, { toggle(2) }, { if (hourCol == 0) Text("تلقائي", color = Soft, fontSize = 14.sp) else Dot(hourCol) }) {
            ColorChooser(hourCol, allowAuto = true) { hourCol = it; Prefs.setHourColor(ctx, it); WidgetUpdater.updateAll(ctx) }
        }
        ExpandRow("لون الدقايق والعقرب", open == 3, { toggle(3) }, { Dot(accent) }) { ColorChooser(accent) { onAccent(it) } }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = {
                if (!WidgetUpdater.requestPin(ctx, AnalogWidgetProvider::class.java))
                    Toast.makeText(ctx, "أضف ودجت «ساعة عقارب» من قائمة الودجت", Toast.LENGTH_LONG).show()
            },
            modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = OnBg, contentColor = InkOn)
        ) { Text("إضافة ودجت ساعة عقارب", fontWeight = FontWeight.Medium, fontSize = 16.sp) }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                if (!WidgetUpdater.requestPin(ctx, ClockWidgetProvider::class.java))
                    Toast.makeText(ctx, "أضف ودجت «ساعة رقمية» من قائمة الودجت", Toast.LENGTH_LONG).show()
            },
            modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp)
        ) { Text("إضافة ودجت ساعة رقمية", fontWeight = FontWeight.Medium, fontSize = 16.sp, color = OnBg) }
        Spacer(Modifier.height(12.dp))
        if (sel.digital) Text("ودجت العقارب بياخد الشكل «كحلي فاخر» لما تختار شكل رقمي، والودجت الرقمي بياخد الفونت اللي اخترته.", fontSize = 13.sp, color = Soft)
        Text("لون الودجت وشفافيته بيتظبطوا من تاب «الودجت».", fontSize = 13.sp, color = Soft)
        Spacer(Modifier.height(24.dp))
    }
}
