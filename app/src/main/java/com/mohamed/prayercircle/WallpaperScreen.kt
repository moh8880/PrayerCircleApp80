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
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.SwapHoriz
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
fun WallpaperScreen(now: Long, state: PrayerUiState, accent: Int, fontKey: String, onAccent: (Int) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var bgId by remember { mutableIntStateOf(Prefs.wpBg(ctx)) }
    var clock by remember { mutableIntStateOf(Prefs.wpClock(ctx)) }
    var scale by remember { mutableFloatStateOf(Prefs.wpScale(ctx)) }
    var pos by remember { mutableIntStateOf(Prefs.wpPos(ctx)) }
    var showPrayer by remember { mutableStateOf(Prefs.wpPrayer(ctx)) }
    var customVer by remember { mutableLongStateOf(Prefs.customVer(ctx)) }
    var busy by remember { mutableStateOf(false) }
    var auto by remember { mutableStateOf(Prefs.wpAuto(ctx)) }
    var swap by remember { mutableStateOf(Prefs.wpSwap(ctx)) }
    var primary by remember { mutableIntStateOf(Prefs.wpPrimary(ctx)) }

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

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            busy = true
            Toast.makeText(ctx, "بيتم تجهيز الفيديو…", Toast.LENGTH_SHORT).show()
            val ok = withContext(Dispatchers.IO) {
                try {
                    val tmp = java.io.File(ctx.filesDir, "video_tmp.mp4")
                    ctx.contentResolver.openInputStream(uri)?.use { inp -> FileOutputStream(tmp).use { inp.copyTo(it) } }
                    val mmr = android.media.MediaMetadataRetriever()
                    mmr.setDataSource(tmp.absolutePath)
                    val frame = mmr.getFrameAtTime(0) ?: mmr.frameAtTime
                    mmr.release()
                    if (frame == null) false else {
                        FileOutputStream(Backgrounds.videoFrameFile(ctx)).use { frame.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                        tmp.renameTo(Backgrounds.videoFile(ctx))
                        true
                    }
                } catch (e: Exception) { false }
            }
            busy = false
            if (ok) {
                Prefs.bumpCustomVer(ctx); customVer = Prefs.customVer(ctx)
                bgId = Backgrounds.VIDEO; Prefs.setWpBg(ctx, bgId)
                Toast.makeText(ctx, "الفيديو جاهز — دوس «تطبيق الخلفية بالساعة الحية»", Toast.LENGTH_LONG).show()
            } else Toast.makeText(ctx, "تعذر فتح الفيديو", Toast.LENGTH_SHORT).show()
        }
    }
    val videoThumb = remember(customVer) {
        if (Backgrounds.videoFrameFile(ctx).exists()) Backgrounds.load(ctx, Backgrounds.VIDEO, 150, 300) else null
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
                            @Suppress("UNUSED_VARIABLE") val deps = listOf(auto, swap, primary, accent, fontKey)
                            val look = WallpaperComposer.look(ctx, previewBg, "prev-$bgId-$customVer", clock)
                            WallpaperComposer.draw(it.nativeCanvas, size.width, size.height, previewBg, clock, look, scale, pos,
                                showPrayer, state, cal, now)
                        }
                    }
                    Box(
                        Modifier.align(Alignment.TopCenter).padding(top = 8.dp).width(70.dp).height(18.dp)
                            .clip(RoundedCornerShape(50)).background(Color.Black)
                    )
                    if (bgId == Backgrounds.VIDEO) Row(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp).clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Movie, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("فيديو — بيتحرك في الخلفية الحية", color = Color.White, fontSize = 10.sp)
                    }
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
            item {
                Box(
                    Modifier.width(70.dp).height(130.dp).clip(RoundedCornerShape(16.dp))
                        .background(Navy.copy(alpha = 0.06f))
                        .border(if (bgId == Backgrounds.VIDEO) 3.dp else 1.dp, if (bgId == Backgrounds.VIDEO) Red else Navy.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                        .clickable {
                            if (videoThumb != null && bgId != Backgrounds.VIDEO) { bgId = Backgrounds.VIDEO; Prefs.setWpBg(ctx, bgId) }
                            else videoPicker.launch("video/*")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (videoThumb != null) Image(videoThumb.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.85f)).padding(6.dp)) {
                        Icon(Icons.Filled.Movie, null, tint = Red)
                        Text(if (videoThumb != null && bgId == Backgrounds.VIDEO) "غيّر الفيديو" else "فيديو", fontSize = 11.sp, color = Navy, fontWeight = FontWeight.Bold)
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
        SectionTitle("ألوان الساعة")
        val picked = remember(bgId, customVer) { ColorExtract.pick(previewBg, "prev-$bgId-$customVer") }
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ألوان تلقائية من الخلفية", fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.weight(1f))
                    Switch(
                        checked = auto, onCheckedChange = { auto = it; Prefs.setWpAuto(ctx, it) },
                        colors = SwitchDefaults.colors(checkedTrackColor = Red, checkedThumbColor = Color.White)
                    )
                }
                Spacer(Modifier.height(8.dp))
                val c1 = if (auto) picked.first else primary
                val c2 = if (auto) picked.second else accent
                val (hc, mc) = if (swap) Pair(c2, c1) else Pair(c1, c2)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Swatch("الساعات", hc); Spacer(Modifier.width(12.dp)); Swatch("الدقايق", mc)
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = { swap = !swap; Prefs.setWpSwap(ctx, swap) }, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Filled.SwapHoriz, null, tint = Navy); Spacer(Modifier.width(4.dp))
                        Text("اعكس", color = Navy, fontWeight = FontWeight.Bold)
                    }
                }
                if (!auto) {
                    Spacer(Modifier.height(12.dp))
                    Text("لون الساعات", fontSize = 13.sp, color = Muted)
                    ColorRow(primary) { primary = it; Prefs.setWpPrimary(ctx, it) }
                    Spacer(Modifier.height(8.dp))
                    Text("لون الدقايق", fontSize = 13.sp, color = Muted)
                    ColorRow(accent) { onAccent(it) }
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
                    value = scale, onValueChange = { scale = it; Prefs.setWpScale(ctx, it) }, valueRange = 0.4f..0.98f,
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
        Spacer(Modifier.height(18.dp))
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Navy.copy(alpha = 0.05f))
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, null, tint = Red); Spacer(Modifier.width(8.dp))
                    Text("ساعة شاشة القفل (سامسونج)", fontWeight = FontWeight.Black, color = Navy)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "سامسونج مش بيسمح بالخلفية الحية على القفل. حط الخلفية على القفل من زرار «القفل» فوق " +
                        "(ولو فيديو: من إعدادات الخلفية في سامسونج اختار نفس الفيديو للقفل)، " +
                        "وبعدين: الإعدادات ← شاشة القفل ← تعديل ← دوس على الساعة، واختار الفونت وحط اللونين دول:",
                    fontSize = 13.sp, color = Ink
                )
                Spacer(Modifier.height(8.dp))
                val lc = remember(bgId, customVer, auto, swap, primary, accent) {
                    val l = WallpaperComposer.look(ctx, previewBg, "prev-$bgId-$customVer", 8)
                    Pair(l.primary ?: android.graphics.Color.WHITE, l.accent)
                }
                Row { Swatch("الساعات", lc.first, true); Spacer(Modifier.width(16.dp)); Swatch("الدقايق", lc.second, true) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Swatch(label: String, color: Int, hex: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color(color)).border(1.dp, Navy.copy(alpha = 0.2f), CircleShape))
        Spacer(Modifier.width(6.dp))
        Column {
            Text(label, fontSize = 12.sp, color = Navy, fontWeight = FontWeight.Bold)
            if (hex) Text(String.format("#%06X", 0xFFFFFF and color), fontSize = 11.sp, color = Muted)
        }
    }
}

@Composable
private fun ColorRow(selected: Int, onPick: (Int) -> Unit) {
    val list = listOf(0xFFFFFFFF.toInt()) + accentChoices.filter { it != 0xFFFFFFFF.toInt() } + listOf(0xFF76FF03.toInt(), 0xFF00E5FF.toInt(), 0xFFFF4081.toInt())
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
        items(list) { col ->
            val on = col == selected
            Box(
                Modifier.size(if (on) 34.dp else 28.dp).clip(CircleShape).background(Color(col))
                    .border(if (on) 3.dp else 1.dp, if (on) Navy else Color(0x33000000), CircleShape)
                    .clickable { onPick(col) }
            )
        }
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
