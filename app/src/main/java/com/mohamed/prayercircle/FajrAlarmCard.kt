package com.mohamed.prayercircle

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FajrAlarmCard(now: Long) {
    val ctx = LocalContext.current
    var on by remember { mutableStateOf(Prefs.fajrAlarm(ctx)) }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun enable(v: Boolean) {
        on = v; Prefs.setFajrAlarm(ctx, v); FajrAlarm.schedule(ctx)
        if (v && Build.VERSION.SDK_INT >= 33) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
        if (v && Build.VERSION.SDK_INT >= 34) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            if (!nm.canUseFullScreenIntent()) try {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + ctx.packageName)))
            } catch (_: Exception) {}
        }
    }

    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("منبه الفجر", fontSize = 17.sp, fontWeight = FontWeight.Black, color = Navy)
                    Text("يرن على الفجر، وبعده بـ 5 دقايق، وبعده بـ 10 دقايق", fontSize = 12.sp, color = Muted)
                }
                Switch(checked = on, onCheckedChange = { enable(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Red, checkedThumbColor = Color.White))
            }
            if (on) {
                val times = remember(now / 60_000L, on) { FajrAlarm.nextTimes(ctx) }
                Spacer(Modifier.height(8.dp))
                Text(if (times.isEmpty()) "—" else "الرنات الجاية: " + times.joinToString("  •  ") { FajrAlarm.fmt(ctx, it) },
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Navy)
                val pm = ctx.getSystemService(PowerManager::class.java)
                if (!pm.isIgnoringBatteryOptimizations(ctx.packageName)) {
                    Spacer(Modifier.height(8.dp))
                    Text("عشان سامسونج ما يقفلش المنبه، اسمح للتطبيق يشتغل من غير قيود البطارية:", fontSize = 12.sp, color = Muted)
                    OutlinedButton(onClick = {
                        try {
                            ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + ctx.packageName)))
                        } catch (_: Exception) {
                            ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)))
                        }
                    }, modifier = Modifier.padding(top = 4.dp)) { Text("السماح", color = Navy, fontWeight = FontWeight.Bold) }
                }
                OutlinedButton(onClick = {
                    ctx.startService(Intent(ctx, FajrAlarmService::class.java).putExtra("offset", 0))
                }, modifier = Modifier.padding(top = 4.dp)) { Text("جرّب الرنة دلوقتي", color = Navy, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
