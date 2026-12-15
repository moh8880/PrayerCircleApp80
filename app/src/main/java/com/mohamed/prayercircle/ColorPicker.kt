package com.mohamed.prayercircle

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Big palette: 3 rows of ready colours + a custom hue/brightness mixer. */
val bigPalette: List<Int> = run {
    val l = ArrayList<Int>()
    // row 1: whites, greys, golds, warm
    listOf(0xFFFFFFFF, 0xFFF5F0E6, 0xFFE0E0E0, 0xFFB0BEC5, 0xFF78909C, 0xFFFFF59D, 0xFFFFE082, 0xFFFFD54F,
        0xFFFFC300, 0xFFD4AF37, 0xFFC9A227, 0xFFFFAB40, 0xFFFF7A00, 0xFFFF5722, 0xFFE63946, 0xFFD50000,
        0xFFB71C1C, 0xFF8D6E63, 0xFF5D4037).forEach { l.add(it.toInt()) }
    // row 2: pinks, purples, blues
    listOf(0xFFFF80AB, 0xFFFF4081, 0xFFE91E63, 0xFFF48FB1, 0xFFCE93D8, 0xFFB388FF, 0xFF9C27B0, 0xFF7C4DFF,
        0xFF6C5CE7, 0xFF673AB7, 0xFF3F51B5, 0xFF1E4FC2, 0xFF2F6FED, 0xFF1D3C8F, 0xFF448AFF, 0xFF82B1FF,
        0xFF4FC3F7, 0xFF03A9F4, 0xFF00B0FF).forEach { l.add(it.toInt()) }
    // row 3: cyans, greens, limes
    listOf(0xFF80DEEA, 0xFF00E5FF, 0xFF00BCD4, 0xFF26C6DA, 0xFF1DE9B6, 0xFF00B894, 0xFF009688, 0xFF64FFDA,
        0xFF69F0AE, 0xFF2ECC71, 0xFF00C853, 0xFF4CAF50, 0xFF2E7D32, 0xFF8BC34A, 0xFFB2FF59, 0xFFCDDC39,
        0xFFEEFF41, 0xFF0A2463, 0xFF000000).forEach { l.add(it.toInt()) }
    l
}

@Composable
fun ColorChooser(selected: Int, allowAuto: Boolean = false, onPick: (Int) -> Unit) {
    val rows = bigPalette.chunked((bigPalette.size + 2) / 3)
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            rows.forEachIndexed { ri, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)) {
                    if (allowAuto && ri == 0) {
                        val on = selected == 0
                        Box(
                            Modifier.clip(RoundedCornerShape(50)).background(if (on) Navy else Navy.copy(alpha = 0.08f))
                                .clickable { onPick(0) }.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) { Text("تلقائي", color = if (on) Color.White else Navy, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                    }
                    row.forEach { col -> Swatch(col, col == selected) { onPick(col) } }
                }
            }
        }
        // custom mixer
        val hsv = remember(selected) { FloatArray(3).also { android.graphics.Color.colorToHSV(if (selected == 0) 0xFFE63946.toInt() else selected, it) } }
        var hue by remember(selected) { mutableFloatStateOf(hsv[0]) }
        var light by remember(selected) { mutableFloatStateOf(if (hsv[1] < 1f) 1f + (1f - hsv[1]) else hsv[2]) }
        fun mix(h: Float, l: Float): Int =
            if (l <= 1f) android.graphics.Color.HSVToColor(floatArrayOf(h, 1f, l.coerceAtLeast(0.15f)))
            else android.graphics.Color.HSVToColor(floatArrayOf(h, (2f - l).coerceIn(0f, 1f), 1f))
        var custom by remember(selected) { mutableStateOf(mix(hue, light)) }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            Text("لون حر", fontWeight = FontWeight.Bold, color = Navy, fontSize = 12.sp)
            Box(Modifier.padding(start = 8.dp)) { Swatch(custom, custom == selected) { onPick(custom) } }
        }
        Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(10.dp).clip(RoundedCornerShape(5.dp))
            .background(Brush.horizontalGradient((0..6).map { Color(android.graphics.Color.HSVToColor(floatArrayOf(it * 60f, 1f, 1f))) })))
        Slider(value = hue, valueRange = 0f..360f,
            onValueChange = { hue = it; custom = mix(hue, light) }, onValueChangeFinished = { onPick(custom) },
            colors = SliderDefaults.colors(thumbColor = Color(custom), activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent))
        Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
            .background(Brush.horizontalGradient(listOf(Color(mix(hue, 0.15f)), Color(mix(hue, 1f)), Color.White))))
        Slider(value = light, valueRange = 0.15f..2f,
            onValueChange = { light = it; custom = mix(hue, light) }, onValueChangeFinished = { onPick(custom) },
            colors = SliderDefaults.colors(thumbColor = Color(custom), activeTrackColor = Color.Transparent, inactiveTrackColor = Color.Transparent))
    }
}

@Composable
private fun Swatch(col: Int, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(if (on) 34.dp else 28.dp).clip(CircleShape).background(Color(col))
            .border(if (on) 3.dp else 1.dp, if (on) Navy else Color(0x33000000), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (on) Icon(Icons.Filled.Check, null, tint = if (androidx.core.graphics.ColorUtils.calculateLuminance(col) > 0.6) Navy else Color.White,
            modifier = Modifier.size(16.dp))
    }
}
