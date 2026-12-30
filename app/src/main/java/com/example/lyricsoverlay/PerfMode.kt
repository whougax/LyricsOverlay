package com.example.lyricsoverlay

import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager

/**
 * Performance Mode: animatation target at the phone's real refresh rate.
 * OFF (default): every motion is capped at 60 FPS, which is gentler on the battery.
 * ON: the target follows the current display mode (60/90/120/…), and is re-read
 * whenever the user changes the system refresh-rate setting.
 *
 * Choreographer, not a fixed-delay timer, drives the visuals, so the pacing tracks
 * whatever refresh rate the panel actually runs.
 */
object PerfMode {
    private val prefsKey = "perf_mode"

    fun enabled(c: Context): Boolean = Style.prefs(c).getBoolean(prefsKey, false)
    fun setEnabled(c: Context, on: Boolean): Boolean {
        val target = setEnabledImpl(c, on)
        return target
    }

    private fun setEnabledImpl(c: Context, on: Boolean): Boolean {
        Style.prefs(c).edit().putBoolean(prefsKey, on).apply()
        return on
    }

    fun refreshRate(c: Context): Int {
        val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val d = wm.defaultDisplay
        val modes = d.supportedModes.map { it.refreshRate.toInt() }.distinct()
        if (Build.VERSION.SDK_INT >= 17 && d.mode.refreshRate > 0) return d.mode.refreshRate.toInt()
        return if (enabled(c)) modes.maxOrNull()?.coerceAtLeast(60) ?: 60 else 60
    }

    // The animation frame rate Performance Mode should aim at.
    fun targetFps(c: Context): Int = if (enabled(c)) refreshRate(c) else 60

    // Displayable list, e.g. "120 Hz (display)".
    fun supported(c: Context): List<Int> {
        val wm = c.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val rates = wm.defaultDisplay.supportedModes.map { it.refreshRate.toInt() }
            .distinct().filter { it >= 30 }.sorted()
        return (listOf(60) + rates).distinct()
    }

    fun targetLabel(c: Context): String = "${targetFps(c)} FPS target"
}