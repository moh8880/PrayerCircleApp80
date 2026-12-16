package com.mohamed.prayercircle

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Fajr alarm: rings at Fajr, then 5 and 10 minutes after it. */
object FajrAlarm {
    val OFFSETS = listOf(0, 5, 10)
    const val CHANNEL = "fajr_alarm_v1"
    const val NOTIF_ID = 4401

    fun label(offset: Int) = if (offset == 0) "حان الآن موعد صلاة الفجر" else "مرّ على أذان الفجر $offset دقائق"

    /** Next alarm times (millis) for display; empty when disabled. */
    fun nextTimes(ctx: Context): List<Long> {
        if (!Prefs.fajrAlarm(ctx)) return emptyList()
        val f = PrayerCalculator.nextFajr(Cities.current(ctx), OFFSETS.last())
        val now = System.currentTimeMillis()
        return OFFSETS.map { f + it * 60_000L }.filter { it > now }
    }

    private fun pi(ctx: Context, offset: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 9100 + offset,
            Intent(ctx, FajrAlarmReceiver::class.java).putExtra("offset", offset),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        OFFSETS.forEach { am.cancel(pi(ctx, it)) }
        if (!Prefs.fajrAlarm(ctx)) return
        val f = PrayerCalculator.nextFajr(Cities.current(ctx), OFFSETS.last())
        val now = System.currentTimeMillis()
        val show = PendingIntent.getActivity(ctx, 9199, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        OFFSETS.forEach { off ->
            val t = f + off * 60_000L
            if (t > now) {
                try {
                    am.setAlarmClock(AlarmManager.AlarmClockInfo(t, show), pi(ctx, off))
                } catch (e: SecurityException) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi(ctx, off))
                }
            }
        }
    }

    fun fmt(ctx: Context, t: Long): String =
        SimpleDateFormat("h:mm a", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone(Cities.current(ctx).tz) }
            .format(Date(t)).replace("AM", "ص").replace("PM", "م")

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "منبه الفجر", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null); enableVibration(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            })
        }
    }
}

class FajrAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val off = intent.getIntExtra("offset", 0)
        val si = Intent(ctx, FajrAlarmService::class.java).putExtra("offset", off)
        try {
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(si) else ctx.startService(si)
        } catch (e: Exception) {
            // last resort: open the alarm screen directly
            ctx.startActivity(Intent(ctx, AlarmActivity::class.java).putExtra("offset", off).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        if (off == FajrAlarm.OFFSETS.last()) {
            // schedule tomorrow's set a little after the last ring
            Handler(Looper.getMainLooper()).postDelayed({ FajrAlarm.schedule(ctx) }, 2_000)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        FajrAlarm.schedule(ctx)
        WidgetUpdater.updateAll(ctx)
    }
}

class FajrAlarmService : Service() {
    private var player: MediaPlayer? = null
    private var wake: PowerManager.WakeLock? = null
    private val h = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP") { stopSelf(); return START_NOT_STICKY }
        val off = intent?.getIntExtra("offset", 0) ?: 0
        FajrAlarm.ensureChannel(this)
        val full = PendingIntent.getActivity(this, 9200, Intent(this, AlarmActivity::class.java).putExtra("offset", off)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 9201, Intent(this, FajrAlarmService::class.java).setAction("STOP"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = Notification.Builder(this, FajrAlarm.CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle("منبه الفجر")
            .setContentText(FajrAlarm.label(off))
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "إيقاف", stop).build())
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(FajrAlarm.NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(FajrAlarm.NOTIF_ID, n)

        wake = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "prayercircle:fajr").apply { acquire(3 * 60_000L) }
        startSound()
        startVibrate()
        // try to bring the full-screen page up even when the screen is already on
        try { startActivity(Intent(this, AlarmActivity::class.java).putExtra("offset", off).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
        h.removeCallbacksAndMessages(null)
        h.postDelayed({ stopSelf() }, 2 * 60_000L)   // ring max 2 minutes
        return START_NOT_STICKY
    }

    private fun startSound() {
        player?.release()
        val uri = RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        player = try {
            MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                setDataSource(this@FajrAlarmService, uri)
                isLooping = true
                prepare(); start()
            }
        } catch (e: Exception) { null }
    }

    private fun vibrator(): Vibrator =
        if (Build.VERSION.SDK_INT >= 31) (getSystemService(VibratorManager::class.java)).defaultVibrator
        else @Suppress("DEPRECATION") (getSystemService(VIBRATOR_SERVICE) as Vibrator)

    private fun startVibrate() {
        try { vibrator().vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 0)) } catch (_: Exception) {}
    }

    override fun onDestroy() {
        h.removeCallbacksAndMessages(null)
        try { player?.stop() } catch (_: Exception) {}
        player?.release(); player = null
        try { vibrator().cancel() } catch (_: Exception) {}
        wake?.let { if (it.isHeld) it.release() }
        sendBroadcast(Intent(AlarmActivity.ACTION_CLOSE).setPackage(packageName))
        super.onDestroy()
    }
}
