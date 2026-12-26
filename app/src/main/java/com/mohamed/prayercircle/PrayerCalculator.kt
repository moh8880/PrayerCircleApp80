package com.mohamed.prayercircle

import android.content.Context
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class PrayerItem(val name: String, val time: Date, val clock: String, val ampm: String) {
    val label: String get() = "$clock $ampm"
}

data class PrayerUiState(
    val city: City,
    val items: List<PrayerItem>,
    val nextIndex: Int,
    val isTomorrow: Boolean,
    val nextName: String,
    val nextLabel: String,
    val nextMillis: Long,
    val prevMillis: Long
) {
    fun remainingMs(now: Long = System.currentTimeMillis()) = (nextMillis - now).coerceAtLeast(0L)
    fun progress(now: Long = System.currentTimeMillis()): Float {
        val total = (nextMillis - prevMillis).coerceAtLeast(1L)
        return ((now - prevMillis).toFloat() / total).coerceIn(0f, 1f)
    }
}

object PrayerCalculator {
    val NAMES = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")

    fun getPrayerState(ctx: Context): PrayerUiState = compute(Cities.current(ctx))

    private fun times(city: City, cal: Calendar): PrayerTimes {
        val params = (if (city.makkahMethod) CalculationMethod.UMM_AL_QURA else CalculationMethod.EGYPTIAN).parameters
        params.madhab = Madhab.SHAFI
        val dc = DateComponents(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        return PrayerTimes(Coordinates(city.lat, city.lng), dc, params)
    }

    private fun list(pt: PrayerTimes): List<Date> =
        listOf(pt.fajr, pt.sunrise, pt.dhuhr, pt.asr, pt.maghrib, pt.isha)

    fun compute(city: City, now: Long = System.currentTimeMillis()): PrayerUiState {
        val tz = TimeZone.getTimeZone(city.tz)
        val today = Calendar.getInstance(tz).apply { timeInMillis = now }
        val todayTimes = list(times(city, today))
        val fmt = SimpleDateFormat("h:mm", Locale.ENGLISH).apply { timeZone = tz }
        val ampmFmt = SimpleDateFormat("a", Locale.ENGLISH).apply { timeZone = tz }
        fun item(i: Int, d: Date) = PrayerItem(NAMES[i], d, fmt.format(d), if (ampmFmt.format(d) == "AM") "ص" else "م")
        val items = todayTimes.mapIndexed { i, d -> item(i, d) }

        val idx = todayTimes.indexOfFirst { it.time > now }
        return if (idx >= 0) {
            val prev = if (idx > 0) todayTimes[idx - 1].time else {
                val y = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
                list(times(city, y))[5].time
            }
            PrayerUiState(city, items, idx, false, NAMES[idx], items[idx].label, todayTimes[idx].time, prev)
        } else {
            val t = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
            val fajr = list(times(city, t))[0]
            val it0 = item(0, fajr)
            val shown = listOf(it0) + items.drop(1)
            PrayerUiState(city, shown, 0, true, NAMES[0], it0.label, fajr.time, todayTimes[5].time)
        }
    }

    /** Fajr whose last alarm (fajr + lastOffsetMin) is still ahead: today's or tomorrow's. */
    fun nextFajr(city: City, lastOffsetMin: Int, now: Long = System.currentTimeMillis()): Long {
        val tz = TimeZone.getTimeZone(city.tz)
        val today = Calendar.getInstance(tz).apply { timeInMillis = now }
        val f = times(city, today).fajr.time
        if (f + lastOffsetMin * 60_000L > now) return f
        val t = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        return times(city, t).fajr.time
    }

    fun formatRemaining(ms: Long, seconds: Boolean): String {
        val totalSec = ms / 1000
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (seconds) String.format(Locale.ENGLISH, "%02d:%02d:%02d", h, m, s)
        else String.format(Locale.ENGLISH, "%d:%02d", h, m)
    }
}

object DateText {
    fun hijri(now: Long = System.currentTimeMillis()): String = try {
        val loc = android.icu.util.ULocale("ar@calendar=islamic-umalqura")
        val cal = android.icu.util.Calendar.getInstance(loc)
        cal.timeInMillis = now
        val df = android.icu.text.SimpleDateFormat("d MMMM y", loc)
        df.calendar = cal
        df.format(Date(now)) + " هـ"
    } catch (e: Exception) { "" }

    fun gregorian(now: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("EEEE، d MMMM yyyy", Locale("ar", "EG")).format(Date(now))

    /** «السبت 26 ديسمبر» with western digits, like the prayer times. */
    fun short(now: Long = System.currentTimeMillis()): String =
        western(SimpleDateFormat("EEEE d MMMM", Locale("ar", "EG")).format(Date(now)))

    fun western(s: String): String = s.map { if (it in '\u0660'..'\u0669') '0' + (it - '\u0660') else it }.joinToString("")
}
