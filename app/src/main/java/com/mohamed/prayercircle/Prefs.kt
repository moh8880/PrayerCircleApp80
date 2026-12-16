package com.mohamed.prayercircle

import android.content.Context
import android.content.SharedPreferences

object Palette2 {
    const val NAVY = 0xFF0A2463.toInt()
    const val NAVY_DEEP = 0xFF06143A.toInt()
    const val BLUE = 0xFF1D3C8F.toInt()
    const val RED = 0xFFE63946.toInt()
    const val RED_DEEP = 0xFF8D0F1E.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val INK = 0xFF0F172A.toInt()
    const val MUTED = 0xFF6B7A90.toInt()
}

object Prefs {
    private const val NAME = "prayer_widget_prefs"
    fun sp(c: Context): SharedPreferences = c.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun city(c: Context) = sp(c).getInt("city", 0)
    fun setCity(c: Context, v: Int) = sp(c).edit().putInt("city", v).apply()

    fun clockStyle(c: Context) = sp(c).getInt("clock_style_v2", 0)
    fun setClockStyle(c: Context, v: Int) = sp(c).edit().putInt("clock_style_v2", v).apply()

    fun accent(c: Context) = sp(c).getInt("accent_v2", Palette2.RED)
    fun setAccent(c: Context, v: Int) = sp(c).edit().putInt("accent_v2", v).apply()

    fun widgetBg(c: Context) = sp(c).getInt("widget_bg", 0)
    fun setWidgetBg(c: Context, v: Int) = sp(c).edit().putInt("widget_bg", v).apply()

    fun wpBg(c: Context) = sp(c).getInt("wp_bg", 0)
    fun setWpBg(c: Context, v: Int) = sp(c).edit().putInt("wp_bg", v).apply()

    fun wpClock(c: Context) = sp(c).getInt("wp_clock", 4)
    fun setWpClock(c: Context, v: Int) = sp(c).edit().putInt("wp_clock", v).apply()

    fun wpScale(c: Context) = sp(c).getFloat("wp_scale", 0.62f)
    fun setWpScale(c: Context, v: Float) = sp(c).edit().putFloat("wp_scale", v).apply()

    fun wpPos(c: Context) = sp(c).getInt("wp_pos", 0)
    fun setWpPos(c: Context, v: Int) = sp(c).edit().putInt("wp_pos", v).apply()

    fun wpPrayer(c: Context) = sp(c).getBoolean("wp_prayer", true)
    fun setWpPrayer(c: Context, v: Boolean) = sp(c).edit().putBoolean("wp_prayer", v).apply()

    fun clockFont(c: Context) = sp(c).getString("clock_font", "antonio_thin") ?: "antonio_thin"
    fun setClockFont(c: Context, v: String) = sp(c).edit().putString("clock_font", v).apply()

    fun arabicFont(c: Context) = sp(c).getString("arabic_font", "cairo") ?: "cairo"
    fun setArabicFont(c: Context, v: String) = sp(c).edit().putString("arabic_font", v).apply()

    fun wpAuto(c: Context) = sp(c).getBoolean("wp_auto", true)
    fun setWpAuto(c: Context, v: Boolean) = sp(c).edit().putBoolean("wp_auto", v).apply()

    fun wpSwap(c: Context) = sp(c).getBoolean("wp_swap", false)
    fun setWpSwap(c: Context, v: Boolean) = sp(c).edit().putBoolean("wp_swap", v).apply()

    fun wpPrimary(c: Context) = sp(c).getInt("wp_primary", 0xFFFFFFFF.toInt())
    fun setWpPrimary(c: Context, v: Int) = sp(c).edit().putInt("wp_primary", v).apply()

    fun wBgColor(c: Context) = sp(c).getInt("w_bg_color", Palette2.NAVY)
    fun setWBgColor(c: Context, v: Int) = sp(c).edit().putInt("w_bg_color", v).apply()

    fun wBgAlpha(c: Context) = sp(c).getFloat("w_bg_alpha", 0.92f)
    fun setWBgAlpha(c: Context, v: Float) = sp(c).edit().putFloat("w_bg_alpha", v).apply()

    fun wPattern(c: Context) = sp(c).getFloat("w_pattern", 0.14f)
    fun setWPattern(c: Context, v: Float) = sp(c).edit().putFloat("w_pattern", v).apply()

    fun wNextColor(c: Context) = sp(c).getInt("w_next_color", 0xFFE63946.toInt())
    fun setWNextColor(c: Context, v: Int) = sp(c).edit().putInt("w_next_color", v).apply()

    fun wProgColor(c: Context) = sp(c).getInt("w_prog_color", 0xFF2F6FED.toInt())
    fun setWProgColor(c: Context, v: Int) = sp(c).edit().putInt("w_prog_color", v).apply()

    /** Minutes before the next prayer when the digital widget's countdown turns red. */
    fun warnMin(c: Context) = sp(c).getInt("w_warn_min", 10)
    fun setWarnMin(c: Context, v: Int) = sp(c).edit().putInt("w_warn_min", v).apply()

    fun fajrAlarm(c: Context) = sp(c).getBoolean("fajr_alarm", false)
    fun setFajrAlarm(c: Context, v: Boolean) = sp(c).edit().putBoolean("fajr_alarm", v).apply()

    /** Hours colour for clocks (0 = automatic / style default). */
    fun hourColor(c: Context) = sp(c).getInt("hour_color", 0)
    fun setHourColor(c: Context, v: Int) = sp(c).edit().putInt("hour_color", v).apply()

    fun widgetKey(c: Context) = "${hourColor(c)}-${warnMin(c)}-${wBgColor(c)}-${wBgAlpha(c)}-${wPattern(c)}-${arabicFont(c)}-${clockFont(c)}-${accent(c)}-${wNextColor(c)}-${wProgColor(c)}"

    fun customVer(c: Context) = sp(c).getLong("custom_ver", 0L)
    fun bumpCustomVer(c: Context) = sp(c).edit().putLong("custom_ver", System.currentTimeMillis()).apply()
}
