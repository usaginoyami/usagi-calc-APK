package com.usaginoyami.calc

import android.content.Context

/** O que a calculadora lembra entre uma abertura e outra: histórico, tema, modo científico e graus/radianos. */
class CalcStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("usagi_calc", Context.MODE_PRIVATE)

    var paletteIndex: Int
        get() = prefs.getInt("palette", 0)
        set(v) = prefs.edit().putInt("palette", v).apply()

    var scientific: Boolean
        get() = prefs.getBoolean("scientific", false)
        set(v) = prefs.edit().putBoolean("scientific", v).apply()

    var radians: Boolean
        get() = prefs.getBoolean("radians", false)
        set(v) = prefs.edit().putBoolean("radians", v).apply()

    fun loadHistory(): List<HistoryItem> = HistoryCodec.decode(prefs.getString("history", "").orEmpty())

    fun saveHistory(items: List<HistoryItem>) {
        prefs.edit().putString("history", HistoryCodec.encode(items)).apply()
    }
}
