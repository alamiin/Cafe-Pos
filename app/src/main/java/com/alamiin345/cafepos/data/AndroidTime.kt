package com.alamiin345.cafepos.data

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.edit

class AndroidTicks(private val context: Context) : DeviceTicks {
    override fun elapsedMillis() = SystemClock.elapsedRealtime()

    override fun bootId() = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
}

class PrefsAnchorStore(context: Context, name: String) : AnchorStore {
    private val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun load(): ClockAnchor? {
        if (!prefs.contains("server")) return null
        return ClockAnchor(
            prefs.getLong("server", 0), prefs.getLong("elapsed", 0), prefs.getInt("boot", 0), prefs.getBoolean("estimated", false),
        )
    }

    override fun save(anchor: ClockAnchor) = prefs.edit {
        putLong("server", anchor.serverMillis)
        putLong("elapsed", anchor.elapsedMillis)
        putInt("boot", anchor.bootId)
        putBoolean("estimated", anchor.estimated)
    }
}
