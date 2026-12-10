package com.shishirip.blespam.data

import android.content.Context
import com.shishirip.blespam.ble.SpamEngine

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    AUTO("Auto")
}

/** Small typed wrapper around the shared preferences file. */
class Prefs(context: Context) {

    private val store = context.applicationContext
        .getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var theme: ThemeMode
        get() = runCatching { ThemeMode.valueOf(store.getString(KEY_THEME, ThemeMode.AUTO.name)!!) }
            .getOrDefault(ThemeMode.AUTO)
        set(value) = store.edit().putString(KEY_THEME, value.name).apply()

    var haptics: Boolean
        get() = store.getBoolean(KEY_HAPTICS, true)
        set(value) = store.edit().putBoolean(KEY_HAPTICS, value).apply()

    var extendedAdvertising: Boolean
        get() = store.getBoolean(KEY_EXTENDED, true)
        set(value) = store.edit().putBoolean(KEY_EXTENDED, value).apply()

    var keepScreenOn: Boolean
        get() = store.getBoolean(KEY_KEEP_AWAKE, false)
        set(value) = store.edit().putBoolean(KEY_KEEP_AWAKE, value).apply()

    var intervalMs: Int
        get() = store.getInt(KEY_INTERVAL, SpamEngine.MIN_INTERVAL_MS * 2)
        set(value) = store.edit().putInt(KEY_INTERVAL, value).apply()

    private companion object {
        const val FILE = "ble_spam_settings"
        const val KEY_THEME = "theme"
        const val KEY_HAPTICS = "haptics"
        const val KEY_EXTENDED = "extended_advertising"
        const val KEY_KEEP_AWAKE = "keep_awake"
        const val KEY_INTERVAL = "interval_ms"
    }
}
