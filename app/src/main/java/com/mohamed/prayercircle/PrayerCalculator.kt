package com.mohamed.prayercircle

import com.batoulapps.adhan.*
import com.batoulapps.adhan.data.DateComponents
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

data class PrayerUiState(
    val nextPrayerName: String,
    val nextPrayerTime: String,
    val remainingFormatted: String,
    val progressFraction: Float,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)

object PrayerCalculator {
    fun getPrayerState(lat: Double = 31.2653, lng: Double = 32.3019): PrayerUiState {
        val coordinates = Coordinates(lat, lng)
        val params = CalculationMethod.EGYPTIAN.parameters.apply {
            madhab = Madhab.SHAFI
        }

        val now = Date()
        val dateComponents = DateComponents.from(now)
        val prayerTimes = PrayerTimes(coordinates, dateComponents, params)
        val formatter = SimpleDateFormat("hh:mm", Locale.ENGLISH)

        val nextPrayer = prayerTimes.nextPrayer()
        val (nextName, nextDate, prevDate) = when (nextPrayer) {
            Prayer.FAJR -> Triple("الفجر", prayerTimes.fajr, prayerTimes.isha)
            Prayer.SUNRISE -> Triple("الشروق", prayerTimes.sunrise, prayerTimes.fajr)
            Prayer.DHUHR -> Triple("الظهر", prayerTimes.dhuhr, prayerTimes.sunrise)
            Prayer.ASR -> Triple("العصر", prayerTimes.asr, prayerTimes.dhuhr)
            Prayer.MAGHRIB -> Triple("المغرب", prayerTimes.maghrib, prayerTimes.asr)
            Prayer.ISHA -> Triple("العشاء", prayerTimes.isha, prayerTimes.maghrib)
            else -> {
                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                val tomorrowTimes = PrayerTimes(coordinates, DateComponents.from(cal.time), params)
                Triple("الفجر", tomorrowTimes.fajr, prayerTimes.isha)
            }
        }

        val diffMillis = (nextDate.time - now.time).coerceAtLeast(0L)
        val hours = TimeUnit.MILLISECONDS.toHours(diffMillis)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis) % 60
        val remainingStr = String.format(Locale.ENGLISH, "%02d:%02d", hours, minutes)

        val totalInterval = (nextDate.time - prevDate.time).coerceAtLeast(1L)
        val elapsed = (now.time - prevDate.time).coerceIn(0L, totalInterval)
        val progress = (elapsed.toFloat() / totalInterval.toFloat()).coerceIn(0f, 1f)

        return PrayerUiState(
            nextPrayerName = nextName,
            nextPrayerTime = formatter.format(nextDate),
            remainingFormatted = remainingStr,
            progressFraction = progress,
            fajr = formatter.format(prayerTimes.fajr),
            sunrise = formatter.format(prayerTimes.sunrise),
            dhuhr = formatter.format(prayerTimes.dhuhr),
            asr = formatter.format(prayerTimes.asr),
            maghrib = formatter.format(prayerTimes.maghrib),
            isha = formatter.format(prayerTimes.isha)
        )
    }
}
