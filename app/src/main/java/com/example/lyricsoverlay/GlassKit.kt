package com.example.lyricsoverlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.view.View
import android.widget.FrameLayout
import com.example.liquidglass.GlassMaterial
import com.example.liquidglass.LiquidGlassView

// Liquid glass for our screens, with BitChord's values: a 40% tint of its own base colour,
// a 24dp lens at the edge, 150% saturation, about 8dp blur and a 0.5dp rim.
// The library picks the path for each phone:
// Android 13+ (flagships): lens refraction and edge dispersion.
// Android 12 (e.g. F22): blur and tint, like BitChord's performance mode.
// Older phones: tint only.
object GlassKit {

    // Refraction is invisible over flat colour, so glass sits on a fine dot grid.
    class DotGrid(c: Context, private val dark: Boolean) : View(c) {
        private val dens = resources.displayMetrics.density
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(cv: Canvas) {
            cv.drawColor(if (dark) Color.rgb(14, 14, 18) else Color.rgb(232, 232, 238))
            paint.color = if (dark) Color.argb(120, 255, 255, 255) else Color.argb(110, 0, 0, 0)
            val step = 26f * dens
            val r = 1.2f * dens
            var y = step / 2
            while (y < height) {
                var x = step / 2
                while (x < width) {
                    cv.drawCircle(x, y, r, paint)
                    x += step
                }
                y += step
            }
        }
    }

    private fun LiquidGlassView.bitchord(dens: Float, dark: Boolean, radiusPx: Float) {
        cornerRadius = radiusPx
        material = GlassMaterial.REGULAR
        glassTint = if (dark) Color.argb(102, 0x12, 0x12, 0x12) else Color.argb(102, 0xFA, 0xFA, 0xFA)
        // Android 13+ (lens path): a wider, stronger lens, closer to the web snippet's edge bend.
        // Android 12 ignores these and keeps BitChord's values.
        val lens = Build.VERSION.SDK_INT >= 33
        refractionHeight = (if (lens) 64f else 32f) * dens
        bevelWidth = (if (lens) 96f else 40f) * dens
        refractionFalloff = 0f
        refractionNoFold = true
        dispersionStrength = if (lens) 0.28f else 0.20f
        saturation = 150f
        blurAmount = 0.04f
        edgeHighlightBorderWidth = 1.2f * dens
        enableDynamicBackground = true
        enableAdaptiveTint = true
    }

    // A glass panel with [child] inside it, over a dot grid, inset from the edges by insetDp.
    fun card(c: Context, dark: Boolean, radiusDp: Int, insetDp: Int, child: View): FrameLayout {
        val dens = c.resources.displayMetrics.density
        val inset = (insetDp * dens).toInt()
        val box = FrameLayout(c).apply { clipToOutline = true }
        box.addView(DotGrid(c, dark), FrameLayout.LayoutParams(-1, -1))
        val glass = LiquidGlassView(c).apply { bitchord(dens, dark, radiusDp * dens) }
        glass.addView(child, FrameLayout.LayoutParams(-1, -1))
        box.addView(glass, FrameLayout.LayoutParams(-1, -1).apply {
            setMargins(inset, inset, inset, inset)
        })
        return box
    }

    // A pill-shaped glass surface for a floating bar. Put it after the content it should sample.
    fun pill(c: Context, dark: Boolean, child: View): LiquidGlassView {
        val dens = c.resources.displayMetrics.density
        val glass = LiquidGlassView(c).apply { bitchord(dens, dark, 999f) }
        glass.addView(child, FrameLayout.LayoutParams(-1, -1))
        return glass
    }

    // A glass card panel: translucent surface over a dot grid, inset from the edges by insetDp.
    // Use this for primary panels, buttons, and other navigation elements.
    fun glassPanel(c: Context, dark: Boolean, radiusDp: Int, insetDp: Int, child: View): android.widget.FrameLayout {
        val dens = c.resources.displayMetrics.density
        val inset = (insetDp * dens).toInt()
        val box = FrameLayout(c).apply { clipToOutline = true }
        box.addView(DotGrid(c, dark), FrameLayout.LayoutParams(-1, -1))
        val glass = LiquidGlassView(c).apply { bitchord(dens, dark, radiusDp * dens) }
        glass.addView(child, FrameLayout.LayoutParams(-1, -1))
        box.addView(glass, FrameLayout.LayoutParams(-1, -1).apply {
            setMargins(inset, inset, inset, inset)
        })
        return box
    }
}