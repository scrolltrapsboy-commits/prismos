package com.prism.glass.engine

import android.content.Context

class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("prism", Context.MODE_PRIVATE)
    private fun s(k: String, d: String) = p.getString(k, d) ?: d
    private fun put(k: String, v: String) = p.edit().putString(k, v).apply()
    private fun b(k: String, d: Boolean) = p.getBoolean(k, d)
    private fun putB(k: String, v: Boolean) = p.edit().putBoolean(k, v).apply()

    var host: String get() = s("host", ""); set(v) = put("host", v)
    var port: Int get() = p.getInt("port", 8765); set(v) = p.edit().putInt("port", v).apply()
    var code: String get() = s("code", ""); set(v) = put("code", v)
    var onboarded: Boolean get() = b("onboarded", false); set(v) = putB("onboarded", v)
    var userName: String get() = s("name", "PRISM user"); set(v) = put("name", v)
    var city: String get() = s("city", ""); set(v) = put("city", v)
    var cityLat: Double get() = java.lang.Double.longBitsToDouble(p.getLong("clat", 0)); set(v) = p.edit().putLong("clat", java.lang.Double.doubleToRawLongBits(v)).apply()
    var cityLon: Double get() = java.lang.Double.longBitsToDouble(p.getLong("clon", 0)); set(v) = p.edit().putLong("clon", java.lang.Double.doubleToRawLongBits(v)).apply()
    var followMatch: String get() = s("fm", ""); set(v) = put("fm", v)
    var pushSports: Boolean get() = b("ms", true); set(v) = putB("ms", v)
    var mirrorPhone: Boolean get() = b("mp", true); set(v) = putB("mp", v)
    var showPreviews: Boolean get() = b("prev", true); set(v) = putB("prev", v)
    var fahrenheit: Boolean get() = b("f", false); set(v) = putB("f", v)
    var stepGoal: Int get() = p.getInt("goal", 10000); set(v) = p.edit().putInt("goal", v).apply()
    var stepBaseDay: String get() = s("sbd", ""); set(v) = put("sbd", v)
    var stepBase: Float get() = p.getFloat("sb", 0f); set(v) = p.edit().putFloat("sb", v).apply()
    var home: String get() = s("home", ""); set(v) = put("home", v)
    var work: String get() = s("work", ""); set(v) = put("work", v)
    var favFaces: String get() = s("favs", ""); set(v) = put("favs", v)
    var activeFace: Int get() = p.getInt("face", -1); set(v) = p.edit().putInt("face", v).apply()
    fun flagSlots(): List<Int> = s("slots", "").split(",").mapNotNull { it.toIntOrNull() }
    fun saveSlots(l: List<Int>) = put("slots", l.joinToString(","))
    fun appOn(pkg: String): Boolean = b("app_$pkg", true)
    fun setAppOn(pkg: String, on: Boolean) = putB("app_$pkg", on)
    fun flag(k: String, d: Boolean) = b("flag_$k", d)
    fun setFlag(k: String, v: Boolean) = putB("flag_$k", v)
}
