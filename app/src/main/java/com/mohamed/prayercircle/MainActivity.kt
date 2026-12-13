package com.mohamed.prayercircle

import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

val AppWhite = Color(0xFFFFFFFF)
val AppSurface = Color(0xFFF4F7FB)
val AppRoyalBlue = Color(0xFF0D47A1)
val AppVibrantRed = Color(0xFFD32F2F)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = AppRoyalBlue,
                    secondary = AppVibrantRed,
                    background = AppWhite,
                    surface = AppSurface
                )
            ) {
                PrayerAppScreen()
            }
        }
    }
}

@Composable
fun PrayerAppScreen() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var prayerState by remember { mutableStateOf(PrayerCalculator.getPrayerState()) }
    var selectedMinuteColor by remember { mutableStateOf(Color(0xFF76FF03)) }
    var selectedClockStyle by remember { mutableIntStateOf(0) }
    var wallpaperBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val context = LocalContext.current

    LaunchedEffect(Unit) {
        while (true) {
            prayerState = PrayerCalculator.getPrayerState()
            delay(15_000)
        }
    }

    Scaffold(
        containerColor = AppWhite,
        bottomBar = {
            NavigationBar(containerColor = AppWhite, tonalElevation = 8.dp) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                    label = { Text("المواقيت") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AppRoyalBlue,
                        selectedTextColor = AppRoyalBlue,
                        indicatorColor = AppRoyalBlue.copy(alpha = 0.12f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.WatchLater, contentDescription = null) },
                    label = { Text("الساعات") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AppVibrantRed,
                        selectedTextColor = AppVibrantRed,
                        indicatorColor = AppVibrantRed.copy(alpha = 0.12f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Wallpaper, contentDescription = null) },
                    label = { Text("الخلفيات") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AppRoyalBlue,
                        selectedTextColor = AppRoyalBlue,
                        indicatorColor = AppRoyalBlue.copy(alpha = 0.12f)
                    )
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> CircularPrayerHomeTab(prayerState, context)
                1 -> ClockStylesTab(
                    selectedStyle = selectedClockStyle,
                    minuteColor = selectedMinuteColor,
                    onSelectStyle = { selectedClockStyle = it },
                    onPinClockWidget = {
                        savePrefsAndRequestPin(context, selectedClockStyle, selectedMinuteColor.toArgb(), isPrayerWidget = false)
                    }
                )
                2 -> WallpaperCustomizerTab(
                    bitmap = wallpaperBitmap,
                    minuteColor = selectedMinuteColor,
                    onBitmapSelected = { bmp ->
                        wallpaperBitmap = bmp
                        Palette.from(bmp).generate { palette ->
                            val vibrant = palette?.getVibrantColor(0xFF76FF03.toInt()) ?: 0xFF76FF03.toInt()
                            selectedMinuteColor = Color(vibrant)
                        }
                    },
                    onColorChanged = { selectedMinuteColor = it },
                    onApplyWallpaper = {
                        wallpaperBitmap?.let { bmp ->
                            try {
                                WallpaperManager.getInstance(context).setBitmap(bmp)
                                savePrefsAndRequestPin(context, selectedClockStyle, selectedMinuteColor.toArgb(), isPrayerWidget = false)
                                Toast.makeText(context, "تم تعيين الخلفية بنجاح!", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, "خطأ: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun CircularPrayerHomeTab(state: PrayerUiState, context: Context) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("مواقيت الصلاة", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = AppRoyalBlue)
                Text("بورسعيد، مصر", fontSize = 14.sp, color = Color.Gray)
            }
            OutlinedButton(
                onClick = { savePrefsAndRequestPin(context, 0, AppVibrantRed.toArgb(), isPrayerWidget = true) },
                border = ButtonDefaults.outlinedButtonBorder.copy(brush = SolidColor(AppVibrantRed)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AppVibrantRed)
            ) {
                Icon(Icons.Default.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة ودجت")
            }
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(310.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 14.dp.toPx()
                val radius = (size.minDimension / 2) - 36.dp.toPx()

                drawCircle(
                    color = AppRoyalBlue.copy(alpha = 0.1f),
                    radius = radius,
                    style = Stroke(width = strokeWidth)
                )

                drawArc(
                    brush = Brush.sweepGradient(listOf(AppRoyalBlue, AppVibrantRed, AppRoyalBlue)),
                    startAngle = -90f,
                    sweepAngle = 360f * state.progressFraction,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val angleRad = Math.toRadians((-90.0 + 360.0 * state.progressFraction))
                val dotX = center.x + (radius * cos(angleRad)).toFloat()
                val dotY = center.y + (radius * sin(angleRad)).toFloat()
                drawCircle(color = AppVibrantRed, radius = 9.dp.toPx(), center = Offset(dotX, dotY))
                drawCircle(color = AppWhite, radius = 4.dp.toPx(), center = Offset(dotX, dotY))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.nextPrayerName,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppVibrantRed
                )
                Text(
                    text = state.remainingFormatted,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = AppRoyalBlue
                )
                Text(
                    text = "متبقي على الأذان",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = AppVibrantRed.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = state.nextPrayerTime,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppVibrantRed
                    )
                }
            }
        }

        val prayers = listOf(
            "الفجر" to state.fajr,
            "الشروق" to state.sunrise,
            "الظهر" to state.dhuhr,
            "العصر" to state.asr,
            "المغرب" to state.maghrib,
            "العشاء" to state.isha
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            prayers.forEach { (name, time) ->
                val isNext = name == state.nextPrayerName
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isNext) AppRoyalBlue else AppSurface
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isNext) AppWhite else AppRoyalBlue
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = time,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isNext) AppWhite else Color.DarkGray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClockStylesTab(
    selectedStyle: Int,
    minuteColor: Color,
    onSelectStyle: (Int) -> Unit,
    onPinClockWidget: () -> Unit
) {
    val styles = listOf(
        "النمط الممتد (ساعة أبيض + دقائق ملونة)",
        "النمط العريض (iOS Bold)",
        "النمط الزجاجي المدمج",
        "النمط المزدوج الرأسي"
    )
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text("أشكال الساعات للودجت", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppRoyalBlue)

        styles.forEachIndexed { index, title ->
            val isSelected = selectedStyle == index
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectStyle(index) }
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) AppVibrantRed else Color.LightGray,
                        shape = RoundedCornerShape(16.dp)
                    ),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF152218))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, color = AppWhite, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Row {
                        Text("05", color = AppWhite, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                        Text("01", color = minuteColor, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Button(
            onClick = onPinClockWidget,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppRoyalBlue),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("إضافة الساعة المختارة للشاشة الرئيسية", fontSize = 16.sp, color = AppWhite)
        }
    }
}

@Composable
fun WallpaperCustomizerTab(
    bitmap: Bitmap?,
    minuteColor: Color,
    onBitmapSelected: (Bitmap) -> Unit,
    onColorChanged: (Color) -> Unit,
    onApplyWallpaper: () -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it)) { decoder, _, _ ->
                    decoder.isMutableRequired = true
                }
            } else {
                @Suppress("DEPRECATION")
                MediaStore.Images.Media.getBitmap(context.contentResolver, it)
            }
            onBitmapSelected(bmp)
        }
    }

    val presetColors = listOf(
        Color(0xFF76FF03),
        Color(0xFFFFD600),
        AppVibrantRed,
        Color(0xFF00E5FF),
        Color(0xFFB0BEC5)
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text("تخصيص الخلفية ولون الساعة", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AppRoyalBlue)

        Box(
            modifier = Modifier
                .width(210.dp)
                .height(350.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF1B3B1A))
                .border(3.dp, AppRoyalBlue, RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.TopCenter
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(
                modifier = Modifier.padding(top = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val dateStr = SimpleDateFormat("EEE, MMM d", Locale.ENGLISH).format(Date())
                Text(dateStr, color = AppWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Row {
                    Text(
                        text = "05",
                        color = AppWhite,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-2).sp
                    )
                    Text(
                        text = "01",
                        color = minuteColor,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-2).sp
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = { launcher.launch("image/*") }) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("اختر صورة")
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presetColors) { col ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(
                                width = if (col == minuteColor) 3.dp else 1.dp,
                                color = if (col == minuteColor) AppRoyalBlue else Color.Gray,
                                shape = CircleShape
                            )
                            .clickable { onColorChanged(col) }
                    )
                }
            }
        }

        Button(
            onClick = onApplyWallpaper,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppVibrantRed),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("تطبيق الخلفية وتحديث الساعة", color = AppWhite, fontSize = 16.sp)
        }
    }
}

fun savePrefsAndRequestPin(context: Context, clockStyle: Int, minuteColorInt: Int, isPrayerWidget: Boolean) {
    val prefs = context.getSharedPreferences("prayer_widget_prefs", Context.MODE_PRIVATE)
    prefs.edit()
        .putInt("clock_style", clockStyle)
        .putInt("minute_color", minuteColorInt)
        .apply()

    val appWidgetManager = AppWidgetManager.getInstance(context)
    val provider = if (isPrayerWidget) {
        ComponentName(context, PrayerWidgetProvider::class.java)
    } else {
        ComponentName(context, ClockWidgetProvider::class.java)
    }

    if (appWidgetManager.isRequestPinAppWidgetSupported) {
        appWidgetManager.requestPinAppWidget(provider, null, null)
    } else {
        Toast.makeText(context, "تم الحفظ! أضف الودجت من الشاشة الرئيسية.", Toast.LENGTH_LONG).show()
    }
}
