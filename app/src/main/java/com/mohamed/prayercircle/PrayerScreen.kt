package com.mohamed.prayercircle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/** Home: the sky of the moment, the next prayer, and today's times. Nothing else. */
@Composable
fun PrayerScreen(state: PrayerUiState, now: Long, strips: SideStrips?, onCity: (Int) -> Unit) {
    val ctx = LocalContext.current
    var pick by remember { mutableStateOf(false) }
    var alarm by remember { mutableStateOf(false) }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val visible = maxHeight - NAV_HEIGHT - bottomInset
        val skyMin = topInset + 178.dp + maxWidth * (130f / 360f)
        // On short screens the rows give way first, so all six prayers still fit.
        val rowH = minOf(visible * 0.46f / 6.5f, (visible - skyMin - 28.dp) / 6).coerceIn(40.dp, 56.dp)
        val listH = rowH * 6 + 28.dp
        // Skyline height grows with the width, so the sky needs at least this much for the text above it.
        val skyH = maxOf(visible - listH, skyMin)
        val scroll = rememberScrollState()
        val minute = now / 60_000L * 60_000L
        val sky = remember(state, minute) { SkyClock.at(state, minute) }
        val sun = remember(state, minute) { SkyClock.sunPath(state, minute) }
        val night = remember(state, minute) { SkyClock.nightness(state, minute) }

        Canvas(Modifier.fillMaxSize()) {
            drawRect(sky.ground)
            translate(top = -scroll.value.toFloat()) { drawSky(sky, strips, skyH.toPx(), sun, night) }
        }

        Column(Modifier.fillMaxWidth().height(visible).verticalScroll(scroll)) {
            Column(Modifier.fillMaxWidth().height(skyH).padding(top = topInset + 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Header(state.city.name, now, onCity = { pick = true }, alarmOn = remember(alarm) { Prefs.fajrAlarm(ctx) }, onAlarm = { alarm = true })
                Spacer(Modifier.weight(1f))
                Text(state.nextName, color = OnBg, fontSize = 21.sp)
                Text(PrayerCalculator.formatRemaining(state.remainingMs(now), false), color = OnBg, fontSize = 68.sp, lineHeight = 74.sp,
                    fontWeight = FontWeight(200), style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
                Text(if (state.nextIndex == 1) "باقي على الشروق" else "باقي على الأذان", color = OnBg, fontSize = 14.sp, lineHeight = 18.sp)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(this@BoxWithConstraints.maxWidth * (130f / 360f)))
            }
            Column(Modifier.fillMaxWidth().height(listH).padding(horizontal = 24.dp).padding(top = 16.dp)) {
                state.items.forEachIndexed { i, item ->
                    val next = i == state.nextIndex
                    PrayerRow(item, next, passed = !next && item.time.time < now, line = !next && i != 5 && i + 1 != state.nextIndex, rowH)
                }
            }
        }
    }

    if (alarm) Dialog(onDismissRequest = { alarm = false }) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(PanelSolid).verticalScroll(rememberScrollState()).padding(20.dp)) {
            FajrAlarmCard(now)
            TextButton(onClick = { alarm = false }, modifier = Modifier.align(Alignment.End)) { Text("تمام", color = OnBg) }
        }
    }
    if (pick) CityDialog(state.city.name, onPick = { onCity(it); pick = false }, onClose = { pick = false })
}

@Composable
private fun Header(city: String, now: Long, onCity: () -> Unit, alarmOn: Boolean, onAlarm: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "تغيير المدينة") { onCity() }.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Place, null, tint = OnBg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(city, color = OnBg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(DateText.short(now), color = OnBg, fontSize = 14.sp, lineHeight = 19.sp, maxLines = 1)
            Text(DateText.western(DateText.hijri(now)), color = OnBg.copy(alpha = 0.8f), fontSize = 12.sp, lineHeight = 16.sp, maxLines = 1)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Box(Modifier.size(48.dp).clip(CircleShape).clickable { onAlarm() }, contentAlignment = Alignment.Center) {
                Icon(if (alarmOn) Icons.Filled.NotificationsActive else Icons.Outlined.Notifications, "منبه الفجر", tint = OnBg, modifier = Modifier.size(23.dp))
            }
        }
    }
}

@Composable
private fun PrayerRow(item: PrayerItem, next: Boolean, passed: Boolean, line: Boolean, h: androidx.compose.ui.unit.Dp) {
    val fg = if (next) InkOn else if (passed) Soft else OnBg
    Box(Modifier.fillMaxWidth().height(h).clip(RoundedCornerShape(if (next) 14.dp else 0.dp)).background(if (next) OnBg else Color.Transparent)) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(item.name, color = fg, fontSize = 17.sp, fontWeight = if (next) FontWeight.Medium else FontWeight.Normal)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.clock, color = fg, fontSize = 18.sp, fontWeight = if (next) FontWeight.Medium else FontWeight.Normal)
                Spacer(Modifier.width(5.dp))
                Text(item.ampm, color = fg, fontSize = 13.sp, modifier = Modifier.width(14.dp))
            }
        }
        if (line) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(Hairline))
    }
}

@Composable
private fun CityDialog(current: String, onPick: (Int) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("إغلاق", color = OnBg) } },
        title = { Text("اختر المدينة", fontWeight = FontWeight.Medium, fontSize = 20.sp, color = OnBg) },
        text = {
            LazyColumn(Modifier.heightIn(max = 440.dp)) {
                itemsIndexed(Cities.list) { i, c ->
                    val sel = c.name == current
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (sel) OnBg else Color.Transparent)
                            .clickable { onPick(i) }.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(c.name, color = if (sel) InkOn else OnBg, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        if (sel) Icon(Icons.Outlined.Check, null, tint = InkOn, modifier = Modifier.size(20.dp))
                    }
                }
            }
        },
        containerColor = PanelSolid,
        shape = RoundedCornerShape(24.dp)
    )
}
