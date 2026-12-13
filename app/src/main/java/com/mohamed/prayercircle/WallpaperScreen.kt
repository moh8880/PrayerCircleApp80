package com.mohamed.prayercircle

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.util.Calendar
import kotlin.math.max

@Composable
fun WallpaperScreen(now: Long, state: PrayerUiState, accent: Int) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var bgId by remember { mutableIntStateOf(Prefs.wpBg(ctx)) }
    var clock by remember { mutableIntStateOf(Prefs.wpClock(ctx)) }
    var scale by remember { mutableFloatStateOf(Prefs.wpScale(ctx)) }
    var pos by remember { mutableIntStateOf(Prefs.wpPos(ctx)) }
    var showPrayer by remember { mutableStateOf(Prefs.wpPrayer(ctx)) }
    var customVer by remember { mutableLongStateOf(Prefs.customVer(ctx)) }
    var busy by remember { mutableStateOf(false) }

    val thumbs = remember { Backgrounds.names.indices.map { Backgrounds.render(it, 150, 300) } }
    val customThumb = remember(customVer) {
        if (Backgrounds.customFile(ctx).exists()) Backgrounds.load(ctx, Backgrounds.CUSTOM, 150, 300) else null
    }
    val previewBg = remember(bgId, customVer) { Backgrounds.load(ctx, bgId, 540, 1170) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            busy = true
            val ok = withContext(Dispatchers.IO) {
                try {
                    val bmp = ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, info, _ ->
                        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val longSide = max(info.size.width, info.size.height)
                        if (longSide > 2200) {
                            val f = 2200f / longSide
                            d.setTargetSize((info.size.width * f).toInt(), (info.size.height * f).toInt())
                        }
                    }
                    FileOutputStream(Backgrounds.customFile(ctx)).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                    true
                } catch (e: Exception) { false }
            }
            busy = false
            if (ok) {
                Prefs.bumpCustomVer(ctx); customVer = Prefs.customVer(ctx)
                bgId = Backgrounds.CUSTOM; Prefs.setWpBg(ctx, bgId)
            } else Toast.makeText(ctx, "تعذر فتح الصورة", Toast.LENGTH_SHORT).show()
        }
    }

    fun applyLive() {
        try {
            val i = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(ctx, ClockWallpaperService::class.java))
            ctx.startActivity(i)
        } catch (e: Exception) {
            try { ctx.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } catch (_: Exception) {
                Toast.makeText(ctx, "الجهاز ده مش بيدعم الخلفيات الحية", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun applyStatic(flags: Int) {
        scope.launch {
            busy = true
            val ok = withContext(Dispatchers.IO) {
                try {
                    val dm = ctx.resources.displayMetrics
                    val w = minOf(dm.widthPixels, dm.heightPixels)
                    val h = maxOf(dm.widthPixels, dm.heightPixels)
                    val bmp = Backgrounds.load(ctx, bgId, w, h)
                    WallpaperManager.getInstance(ctx).setBitmap(bmp, null, true, flags)
                    true
                } catch (e: Exception) { false }
            }
            busy = false
            Toast.makeText(ctx, if (ok) "تم تعيين الخلفية ✓" else "حصل خطأ أثناء التعيين", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Text("الخلفيات", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Navy)
        Text("خلفية بساعة حية للشاشة الرئيسية أو شاشة القفل", fontSize = 13.sp, color = Muted)
        Spacer(Modifier.height(16.dp))

        // phone mockup
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.width(230.dp).height(480.dp).clip(RoundedCornerShape(38.dp))
                    .background(Color(0xFF0B0D12)).padding(7.dp)
            ) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(32.dp))) {
                    Canvas(Modifier.fillMaxSize()) {
                        val cal = Calendar.getInstance().apply { timeInMillis = now }
                        drawIntoCanvas {
                            WallpaperComposer.draw(it.nativeCanvas, size.width, size.height, previewBg, clock, accent, scale, pos,
                                showPrayer, state, cal, now)
                        }
                    }
                    Box(
                        Modifier.align(Alignment.TopCenter).padding(top = 8.dp).width(70.dp).height(18.dp)
                            .clip(RoundedCornerShape(50)).background(Color.Black)
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("الخلفية")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Box(
                    Modifier.width(70.dp).height(130.dp).clip(RoundedCornerShape(16.dp))
                        .background(Navy.copy(alpha = 0.06f))
                        .border(if (bgId == Backgrounds.CUSTOM) 3.dp else 1.dp, if (bgId == Backgrounds.CUSTOM) Red else Navy.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                        .clickable { picker.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (customThumb != null) Image(customThumb.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.85f)).padding(6.dp)) {
                        Icon(Icons.Filled.PhotoLibrary, null, tint = Red)
                        Text("صورتي", fontSize = 11.sp, color = Navy, fontWeight = FontWeight.Bold)
                    }
                }
            }
            items(thumbs.indices.toList()) { i ->
                val on = bgId == i
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        thumbs[i].asImageBitmap(), null, contentScale = ContentScale.Crop,
                        modifier = Modifier.width(70.dp).height(130.dp).clip(RoundedCornerShape(16.dp))
                            .border(if (on) 3.dp else 0.dp, if (on) Red else Color.Transparent, RoundedCornerShape(16.dp))
                            .clickable { bgId = i; Prefs.setWpBg(ctx, i) }
                    )
                    Text(Backgrounds.names[i], fontSize = 11.sp, color = if (on) Red else Navy, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SectionTitle("شكل الساعة")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ClockRenderer.styles, key = { it.id }) { st ->
                val on = st.id == clock
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(78.dp).clip(RoundedCornerShape(20.dp)).background(tileBrush(true))
                            .border(if (on) 3.dp else 0.dp, if (on) Red else Color.Transparent, RoundedCornerShape(20.dp))
                            .clickable { clock = st.id; Prefs.setWpClock(ctx, st.id) }
                            .padding(6.dp)
                    ) { ClockFace(st.id, accent, now, Modifier.fillMaxSize(), seconds = false) }
                    Text(st.name, fontSize = 11.sp, color = if (on) Red else Navy, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("حجم الساعة", fontWeight = FontWeight.Bold, color = Navy)
                Slider(
                    value = scale, onValueChange = { scale = it; Prefs.setWpScale(ctx, it) }, valueRange = 0.4f..0.9f,
                    colors = SliderDefaults.colors(thumbColor = Red, activeTrackColor = Red, inactiveTrackColor = Navy.copy(alpha = 0.15f))
                )
                Text("مكان الساعة", fontWeight = FontWeight.Bold, color = Navy)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("فوق", "في النص").forEachIndexed { i, label ->
                        val on = pos == i
                        Box(
                            Modifier.clip(RoundedCornerShape(50)).background(if (on) Navy else Navy.copy(alpha = 0.06f))
                                .clickable { pos = i; Prefs.setWpPos(ctx, i) }.padding(horizontal = 18.dp, vertical = 8.dp)
                        ) { Text(label, color = if (on) Color.White else Navy, fontWeight = FontWeight.Bold) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("عرض الصلاة القادمة تحت الساعة", fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.weight(1f))
                    Switch(
                        checked = showPrayer, onCheckedChange = { showPrayer = it; Prefs.setWpPrayer(ctx, it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = Red, checkedThumbColor = Color.White)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { applyLive() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Red)
        ) {
            Icon(Icons.Filled.AutoAwesome, null); Spacer(Modifier.width(8.dp))
            Text("تطبيق الخلفية بالساعة الحية", fontWeight = FontWeight.Black, fontSize = 16.sp)
        }
        Text(
            "بعد ما تدوس، هيظهرلك اختيار: الشاشة الرئيسية أو الرئيسية وشاشة القفل.",
            fontSize = 12.sp, color = Muted, modifier = Modifier.padding(top = 6.dp, start = 4.dp, end = 4.dp)
        )

        Spacer(Modifier.height(18.dp))
        SectionTitle("خلفية ثابتة (من غير ساعة)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StaticBtn("الرئيسية", Icons.Filled.Home, Modifier.weight(1f), !busy) { applyStatic(WallpaperManager.FLAG_SYSTEM) }
            StaticBtn("القفل", Icons.Filled.Lock, Modifier.weight(1f), !busy) { applyStatic(WallpaperManager.FLAG_LOCK) }
            StaticBtn("الاتنين", Icons.Filled.Smartphone, Modifier.weight(1f), !busy) {
                applyStatic(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionTitle(t: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
        Box(Modifier.size(width = 4.dp, height = 18.dp).clip(CircleShape).background(Red))
        Spacer(Modifier.width(8.dp))
        Text(t, fontSize = 16.sp, fontWeight = FontWeight.Black, color = Navy)
    }
}

@Composable
private fun StaticBtn(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier.height(64.dp), shape = RoundedCornerShape(16.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = Navy, modifier = Modifier.size(20.dp))
            Text(label, color = Navy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}
