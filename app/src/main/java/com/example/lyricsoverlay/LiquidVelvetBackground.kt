package com.example.lyricsoverlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Cinematic dual-tone liquid-velvet background.
 *
 * Seamless infinite loop driven by sinusoidal time; two independently
 * configurable colors blend organically through displacement waves.
 * Colors can be changed at runtime without restarting the animation.
 */
class LiquidVelvetBackground(c: Context) : View(c) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Two independent colors (default crimson + forest green).
    var color1: Int = Color.parseColor("#8B1028")
        set(v) { field = v; invalidate() }
    var color2: Int = Color.parseColor("#123D2B")
        set(v) { field = v; invalidate() }

    private var t = 0f
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val step = object : Runnable {
        override fun run() {
            t += if (PerfMode.enabled(context)) 0.012f else 0.008f
            if (t > 6.2831853f) t -= 6.2831853f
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

        // Deep dark base with darker center for readability.
        cv.drawColor(Color.rgb(4, 4, 8))
        val cx = w * 0.5f
        val cy = h * 0.5f
        val vig = RadialGradient(cx, cy, maxOf(w, h) * 0.7f,
            intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(180, 0, 0, 0)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        paint.shader = vig
        cv.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Liquid velvet displacement waves: blend of the two colors.
        val layers = 6
        for (i in 0 until layers) {
            val fi = i.toFloat()
            val phase = fi * 1.3f + t
            val ampX = 0.18f + 0.06f * sin(t * 0.7f + fi)
            val ampY = 0.14f + 0.05f * cos(t * 0.9f + fi * 0.5f)
            val ox = (0.5f + ampX * sin(phase + t * 0.3f)) * w
            val oy = (0.5f + ampY * cos(phase * 0.8f + t * 0.4f)) * h
            val r = (0.35f + 0.12f * sin(t + fi)) * maxOf(w, h)
            val col = blendColors(color1, color2, (fi / (layers - 1)).coerceIn(0f, 1f))
            val alpha = (60 + 30 * sin(t * 0.5f + fi)).toInt().coerceIn(20, 120)
            paint.shader = RadialGradient(ox, oy, r,
                intArrayOf(withAlpha(col, alpha), withAlpha(col, 0)),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
            cv.drawCircle(ox, oy, r, paint)
            paint.shader = null
        }

        // Caustic-like folds: thin bright ripples.
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f * density
        for (i in 0 until 4) {
            val fi = i.toFloat()
            val r = (0.25f + 0.15f * sin(t * 0.6f + fi)) * maxOf(w, h)
            val ox = (0.5f + 0.2f * sin(t * 0.4f + fi * 2f)) * w
            val oy = (0.5f + 0.2f * cos(t * 0.35f + fi * 1.7f)) * h
            paint.color = Color.argb(40, 255, 255, 255)
            cv.drawCircle(ox, oy, r, paint)
        }
        paint.style = Paint.Style.FILL

        // Film grain: deterministic sparse dots.
        grainPaint.color = Color.argb(18, 255, 255, 255)
        val grainCount = ((w * h) / 12000f).toInt().coerceIn(40, 400)
        for (i in 0 until grainCount) {
            val gx = (i * 97 + (t * 1000).toInt()) % w.toInt()
            val gy = (i * 131 + (t * 700).toInt()) % h.toInt()
            cv.drawCircle(gx.toFloat(), gy.toFloat(), 0.6f * density, grainPaint)
        }

        // Sparse white sparkles.
        sparklePaint.color = Color.argb(200, 255, 255, 255)
        val sparkleCount = 18
        for (i in 0 until sparkleCount) {
            val sx = ((i * 193 + (t * 300).toInt()) % w.toInt()).toFloat()
            val sy = ((i * 271 + (t * 210).toInt()) % h.toInt()).toFloat()
            val twinkle = (sin(t * 2f + i) * 0.5f + 0.5f)
            sparklePaint.alpha = (twinkle * 220f).toInt().coerceIn(0, 255)
            cv.drawCircle(sx, sy, (0.8f + twinkle * 1.2f) * density, sparklePaint)
        }

        // Re-apply darker center vignette so UI stays readable.
        val vig2 = RadialGradient(cx, cy, maxOf(w, h) * 0.55f,
            intArrayOf(Color.argb(140, 0, 0, 0), Color.argb(0, 0, 0, 0)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP)
        paint.shader = vig2
        cv.drawRect(0f, 0f, w, h, paint)
        paint.shader = null
    }

    private fun blendColors(a: Int, b: Int, f: Float): Int {
        val r = (Color.red(a) + (Color.red(b) - Color.red(a)) * f).toInt()
        val g = (Color.green(a) + (Color.green(b) - Color.green(a)) * f).toInt()
        val bl = (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).toInt()
        return Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), bl.coerceIn(0, 255))
    }

    private fun withAlpha(col: Int, a: Int) = Color.argb(a, Color.red(col), Color.green(col), Color.blue(col))
}
