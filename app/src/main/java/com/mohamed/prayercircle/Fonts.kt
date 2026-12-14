package com.mohamed.prayercircle

import android.content.Context
import android.graphics.Typeface

class FontDef(val id: String, val label: String, val file: String?, val wght: Int? = null)

object Fonts {
    val clock = listOf(
        FontDef("sys", "النظام", null),
        FontDef("antonio_thin", "Antonio رفيع", "antonio.ttf", 200),
        FontDef("antonio_bold", "Antonio عريض", "antonio.ttf", 700),
        FontDef("bigsh_thin", "Big Shoulders رفيع", "bigshoulders.ttf", 200),
        FontDef("bigsh_black", "Big Shoulders تقيل", "bigshoulders.ttf", 900),
        FontDef("oswald_thin", "Oswald رفيع", "oswald.ttf", 200),
        FontDef("oswald_bold", "Oswald عريض", "oswald.ttf", 600),
        FontDef("saira_light", "Saira رفيع", "saira.ttf", 300),
        FontDef("saira_bold", "Saira عريض", "saira.ttf", 700),
        FontDef("bebas", "Bebas Neue", "bebas.ttf"),
        FontDef("anton", "Anton", "anton.ttf"),
        FontDef("teko_light", "Teko خفيف", "teko.ttf", 300),
        FontDef("teko_bold", "Teko عريض", "teko.ttf", 600),
        FontDef("orbitron", "Orbitron", "orbitron.ttf", 800),
        FontDef("michroma", "Michroma", "michroma.ttf"),
        FontDef("sharetech", "Digital Mono", "sharetech.ttf"),
        FontDef("vt323", "Retro LCD", "vt323.ttf"),
        FontDef("audiowide", "Audiowide", "audiowide.ttf"),
        FontDef("bungee", "Bungee", "bungee.ttf"),
        FontDef("russo", "Russo One", "russo.ttf"),
        FontDef("righteous", "Righteous", "righteous.ttf"),
        FontDef("rajdhani", "Rajdhani", "rajdhani.ttf"),
        FontDef("poiret", "Poiret أنيق", "poiret.ttf"),
        FontDef("majormono", "Major Mono", "majormono.ttf"),
        FontDef("monoton", "Monoton نيون", "monoton.ttf")
    )

    val arabic = listOf(
        FontDef("sys", "النظام", null),
        FontDef("cairo", "القاهرة", "cairo.ttf", 700),
        FontDef("tajawal", "تجوال", "tajawal.ttf"),
        FontDef("almarai", "المراعي", "almarai.ttf"),
        FontDef("reemkufi", "ريم كوفي", "reemkufi.ttf", 600),
        FontDef("notokufi", "نوتو كوفي", "notokufi.ttf", 700),
        FontDef("kufam", "كوفام", "kufam.ttf", 700),
        FontDef("changa", "تشانجا", "changa.ttf", 600),
        FontDef("elmessiri", "المسيري", "elmessiri.ttf", 600),
        FontDef("readexpro", "ريدكس", "readexpro.ttf", 600),
        FontDef("mada", "مدى", "mada.ttf", 700),
        FontDef("amiri", "أميري (نسخ)", "amiri.ttf"),
        FontDef("arefruqaa", "رقعة", "arefruqaa.ttf"),
        FontDef("harmattan", "هرمتان", "harmattan.ttf"),
        FontDef("marhey", "مرحي", "marhey.ttf", 600),
        FontDef("lalezar", "لاله‌زار", "lalezar.ttf"),
        FontDef("rakkas", "رقّاص", "rakkas.ttf"),
        FontDef("ibmplex", "IBM بلكس", "ibmplex.ttf"),
        FontDef("alexandria", "الإسكندرية", "alexandria.ttf", 700),
        FontDef("rubik", "روبيك", "rubik.ttf", 700),
        FontDef("vazirmatn", "وزير", "vazirmatn.ttf", 700),
        FontDef("baloo", "بالو بهيجان", "baloo.ttf", 700),
        FontDef("lemonada", "ليمونادة", "lemonada.ttf", 600),
        FontDef("playpen", "خط يد", "playpen.ttf", 600),
        FontDef("zain", "زين", "zain.ttf"),
        FontDef("notonaskh", "نسخ نوتو", "notonaskh.ttf", 700),
        FontDef("scheherazade", "شهرزاد", "scheherazade.ttf"),
        FontDef("markazi", "مركزي", "markazi.ttf", 700),
        FontDef("lateef", "لطيف", "lateef.ttf"),
        FontDef("mirza", "ميرزا", "mirza.ttf"),
        FontDef("katibeh", "كاتبة", "katibeh.ttf"),
        FontDef("gulzar", "نستعليق", "gulzar.ttf"),
        FontDef("qahiri", "قاهري كوفي", "qahiri.ttf"),
        FontDef("reemkufifun", "ريم كوفي فن", "reemkufifun.ttf", 700),
        FontDef("reemkufiink", "ريم كوفي ملون", "reemkufiink.ttf"),
        FontDef("jomhuria", "جمهورية", "jomhuria.ttf"),
        FontDef("blaka", "بلاكا", "blaka.ttf")
    )

    private val cache = HashMap<String, Typeface>()

    fun load(ctx: Context, def: FontDef): Typeface {
        val key = "${def.file}-${def.wght}"
        cache[key]?.let { return it }
        val tf = if (def.file == null) Typeface.create("sans-serif", Typeface.BOLD) else try {
            Typeface.Builder(ctx.assets, "fonts/${def.file}").apply {
                if (def.wght != null) setFontVariationSettings("'wght' ${def.wght}")
            }.build() ?: Typeface.DEFAULT_BOLD
        } catch (e: Exception) { Typeface.DEFAULT_BOLD }
        cache[key] = tf
        return tf
    }

    private val variable = setOf("alexandria.ttf", "antonio.ttf", "baloo.ttf", "bigshoulders.ttf", "cairo.ttf", "changa.ttf",
        "elmessiri.ttf", "kufam.ttf", "lemonada.ttf", "mada.ttf", "marhey.ttf", "markazi.ttf", "notokufi.ttf", "notonaskh.ttf",
        "orbitron.ttf", "oswald.ttf", "playpen.ttf", "readexpro.ttf", "reemkufi.ttf", "reemkufifun.ttf", "rubik.ttf", "teko.ttf",
        "vazirmatn.ttf", "saira.ttf")

    /** Hours (heavy) and minutes (two steps lighter) in the chosen clock font. fakeBold = font has no weight axis. */
    class ClockPair(val hours: Typeface, val minutes: Typeface, val fakeBold: Boolean)

    fun clockPair(ctx: Context): ClockPair {
        val def = clockDef(Prefs.clockFont(ctx))
        if (def.file == null) return ClockPair(Typeface.create("sans-serif-black", Typeface.NORMAL), Typeface.create("sans-serif-light", Typeface.NORMAL), false)
        if (def.file in variable) return ClockPair(load(ctx, FontDef(def.id + "_h", "", def.file, 750)), load(ctx, FontDef(def.id + "_m", "", def.file, 250)), false)
        val tf = load(ctx, def)
        return ClockPair(tf, tf, true)
    }

    fun clockDef(id: String) = clock.firstOrNull { it.id == id } ?: clock[0]
    fun arabicDef(id: String) = arabic.firstOrNull { it.id == id } ?: arabic[0]

    /** Clock-number typeface, or null for the style's own default. */
    fun clockTf(ctx: Context): Typeface? = clockDef(Prefs.clockFont(ctx)).let { if (it.file == null) null else load(ctx, it) }
    fun arabicTf(ctx: Context): Typeface? = arabicDef(Prefs.arabicFont(ctx)).let { if (it.file == null) null else load(ctx, it) }
}
