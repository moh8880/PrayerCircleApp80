package com.mohamed.prayercircle

import android.content.Context

data class City(val name: String, val lat: Double, val lng: Double, val tz: String, val makkahMethod: Boolean = false)

object Cities {
    val list = listOf(
        City("بورسعيد", 31.2653, 32.3019, "Africa/Cairo"),
        City("القاهرة", 30.0444, 31.2357, "Africa/Cairo"),
        City("الجيزة", 30.0131, 31.2089, "Africa/Cairo"),
        City("الإسكندرية", 31.2001, 29.9187, "Africa/Cairo"),
        City("الإسماعيلية", 30.5965, 32.2715, "Africa/Cairo"),
        City("السويس", 29.9668, 32.5498, "Africa/Cairo"),
        City("دمياط", 31.4175, 31.8144, "Africa/Cairo"),
        City("المنصورة", 31.0409, 31.3785, "Africa/Cairo"),
        City("طنطا", 30.7865, 31.0004, "Africa/Cairo"),
        City("الزقازيق", 30.5877, 31.5020, "Africa/Cairo"),
        City("بنها", 30.4660, 31.1848, "Africa/Cairo"),
        City("كفر الشيخ", 31.1107, 30.9388, "Africa/Cairo"),
        City("الفيوم", 29.3084, 30.8428, "Africa/Cairo"),
        City("بني سويف", 29.0661, 31.0994, "Africa/Cairo"),
        City("المنيا", 28.1099, 30.7503, "Africa/Cairo"),
        City("أسيوط", 27.1783, 31.1859, "Africa/Cairo"),
        City("سوهاج", 26.5591, 31.6957, "Africa/Cairo"),
        City("قنا", 26.1551, 32.7160, "Africa/Cairo"),
        City("الأقصر", 25.6872, 32.6396, "Africa/Cairo"),
        City("أسوان", 24.0889, 32.8998, "Africa/Cairo"),
        City("توشكى", 22.6170, 31.5000, "Africa/Cairo"),
        City("الغردقة", 27.2579, 33.8116, "Africa/Cairo"),
        City("شرم الشيخ", 27.9158, 34.3299, "Africa/Cairo"),
        City("العريش", 31.1313, 33.7984, "Africa/Cairo"),
        City("مرسى مطروح", 31.3543, 27.2373, "Africa/Cairo"),
        City("العين السخنة", 29.6000, 32.3167, "Africa/Cairo"),
        City("مكة المكرمة", 21.3891, 39.8579, "Asia/Riyadh", true),
        City("المدينة المنورة", 24.5247, 39.5692, "Asia/Riyadh", true),
        City("جدة", 21.4858, 39.1925, "Asia/Riyadh", true),
        City("الرياض", 24.7136, 46.6753, "Asia/Riyadh", true),
        City("الدمام", 26.4207, 50.0888, "Asia/Riyadh", true)
    )

    fun current(c: Context): City = list.getOrElse(Prefs.city(c)) { list[0] }
}
