package com.mohamed.prayercircle

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class AlarmActivity : ComponentActivity() {
    companion object { const val ACTION_CLOSE = "com.mohamed.prayercircle.ALARM_CLOSE" }

    private val closer = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { finish() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        val filter = IntentFilter(ACTION_CLOSE)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(closer, filter, RECEIVER_NOT_EXPORTED) else registerReceiver(closer, filter)
        val off = intent.getIntExtra("offset", 0)
        setContent { AppTheme { AlarmScreen(off) { stop() } } }
    }

    private fun stop() {
        startService(Intent(this, FajrAlarmService::class.java).setAction("STOP"))
        finish()
    }

    override fun onDestroy() {
        try { unregisterReceiver(closer) } catch (_: Exception) {}
        super.onDestroy()
    }
}

@Composable
private fun AlarmScreen(offset: Int, onStop: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(1000) } }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val strips = rememberSideStrips()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawSky(SkyClock.dawn, strips, size.height * 0.72f, null, 0.7f) }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.align(Alignment.TopCenter).padding(top = 110.dp, start = 28.dp, end = 28.dp)) {
            val clock = FajrAlarm.fmt(ctx, now)
            Text(buildAnnotatedString {
                append(clock.substringBefore(" "))
                withStyle(SpanStyle(fontSize = 28.sp, fontWeight = FontWeight.Normal)) { append(" " + clock.substringAfter(" ", "")) }
            }, color = Color.White, fontSize = 72.sp, fontWeight = FontWeight(200))
            Spacer(Modifier.height(18.dp))
            Text(FajrAlarm.label(offset), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("الصلاة خير من النوم", color = Color(0xFFF6D9B8), fontSize = 18.sp)
        }
            Button(onClick = onStop, shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OnBg, contentColor = InkOn),
                modifier = Modifier.align(Alignment.BottomCenter).padding(start = 28.dp, end = 28.dp, bottom = 72.dp).fillMaxWidth().height(68.dp)) {
                Text("إيقاف", fontSize = 22.sp, fontWeight = FontWeight.Medium, color = InkOn)
            }
    }
}
