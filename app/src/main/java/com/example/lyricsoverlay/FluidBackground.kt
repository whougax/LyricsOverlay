package com.example.lyricsoverlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import kotlin.math.sin

// Animated fluid blob background. Drawn with normal Canvas drawing, so the floating bar's glass can
// read it. Colours come from the theme: dark base with the theme's colours in dark mode, whitish base
// with the theme's colours in white mode.
class FluidBackground(
    c: Context,
    private val dark: Boolean = true,
    private val base: Int? = null,
    private val palette: IntArray? = null
) : View(c) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var t = 0f
    private val interpolator = AccelerateDecelerateInterpolator()
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    private data class Blob(
        val cx: Float, val cy: Float, val rx: Float, val ry: Float,
        val speedX: Float, val speedY: Float, val phase: Float, val col: Int
    )

    private val defaultCols = intArrayOf(
        Color.rgb(10, 132, 255), Color.rgb(255, 64, 160), Color.rgb(127, 119, 221),
        Color.rgb(0, 229, 255), Color.rgb(250, 160, 60)
    )

    private fun colour(i: Int): Int {
        val p = palette
        return if (p != null && p.isNotEmpty()) p[i % p.size] else defaultCols[i]
    }

    private val blobs = listOf(
        Blob(0.25f, 0.18f, 0.55f, 0.34f, 0.06f, 0.04f, 0.0f, colour(0)),
        Blob(0.75f, 0.62f, 0.60f, 0.40f, 0.05f, 0.03f, 2.0f, colour(1)),
        Blob(0.10f, 0.80f, 0.50f, 0.30f, 0.04f, 0.05f, 4.0f, colour(2)),
        Blob(0.90f, 0.15f, 0.45f, 0.35f, 0.07f, 0.04f, 6.0f, colour(3)),
        Blob(0.55f, 0.45f, 0.50f, 0.30f, 0.05f, 0.03f, 8.0f, colour(4))
    )

    private val step = object : Runnable {
        override fun run() {
            t += 0.003f
            if (t > 6.28f) t -= 6.28f
            invalidate()
            handler.postDelayed(this, 16)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.post(step)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(step)
        super.onDetachedFromWindow()
    }

    override fun onDraw(cv: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        cv.drawColor(base ?: if (dark) Color.rgb(8, 8, 14) else Color.rgb(236, 238, 244))
        val alpha = if (dark) 80 else 110
        for (b in blobs) {
            val s = interpolator.getInterpolation(sin(t * b.speedX + b.phase) * 0.5f + 0.5f)
            val s2 = interpolator.getInterpolation(sin(t * b.speedY + b.phase + 1.0f) * 0.5f + 0.5f)
            val cx = (b.cx + 0.18f * s) * w
            val cy = (b.cy + 0.18f * s2) * h
            val rx = b.rx * w
            val ry = b.ry * h
            paint.shader = LinearGradient(
                cx - rx, cy - ry, cx + rx, cy + ry,
                intArrayOf(withAlpha(b.col, alpha), withAlpha(b.col, 0)),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            cv.drawCircle(cx, cy, maxOf(rx, ry), paint)
            paint.shader = null
        }
    }

    private fun withAlpha(col: Int, a: Int) = Color.argb(a, Color.red(col), Color.green(col), Color.blue(col))

    companion object {
        // The background for the current theme and mode.
        fun forTheme(c: Context): FluidBackground {
            val dark = Ui.dark(c)
            val idx = Themes.index(c)
            val t = Themes.themed(c)
            if (t == null || t.glass) return FluidBackground(c, dark, null, null)
            if (dark) return FluidBackground(c, true, t.bg, intArrayOf(t.lyric, t.lyric2, t.pColor))
            val l = Themes.lightOf(idx)
            return FluidBackground(c, false, Gfx.lerpColor(Color.WHITE, l.lyric, 0.12f), intArrayOf(l.lyric, l.lyric2, l.pColor))
        }
    }
}
