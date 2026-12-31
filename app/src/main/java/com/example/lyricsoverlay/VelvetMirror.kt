package com.example.lyricsoverlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.View

// Copies the velvet's GPU pixels about 30 times a second, so the bottom bar's glass can refract the
// same animation. Drawn as an ordinary view, so the glass can read it.
class VelvetMirror(c: Context, private val source: SurfaceView) : View(c) {
    private val handler = Handler(Looper.getMainLooper())
    private var bitmap: Bitmap? = null
    private var busy = false
    private val rect = RectF()

    private val tick = object : Runnable {
        override fun run() {
            grab()
            handler.postDelayed(this, 33)
        }
    }

    fun start() {
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    fun stop() {
        handler.removeCallbacks(tick)
    }

    private fun grab() {
        val w = source.width
        val h = source.height
        if (busy || w <= 0 || h <= 0 || !source.holder.surface.isValid) return
        val bmp = bitmap?.takeIf { it.width == w && it.height == h }
            ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bitmap = it }
        busy = true
        try {
            PixelCopy.request(source, bmp, { result ->
                busy = false
                if (result == PixelCopy.SUCCESS) invalidate()
            }, handler)
        } catch (e: Exception) {
            busy = false
        }
    }

    override fun onDraw(cv: Canvas) {
        val b = bitmap ?: return
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        cv.drawBitmap(b, null, rect, null)
    }
}
