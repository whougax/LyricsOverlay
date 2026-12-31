package com.example.lyricsoverlay

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.FrameLayout

// Velvet colours follow the theme. Dark mode: the theme's dark base with its signature tint.
// White mode: a whitish base with the same tint. Default uses your velvet colour settings in dark mode
// and white colours in white mode. Liquid glass uses the default velvet colours.
object VelvetTheme {
    private val WHITE_1 = 0xFFF2ECEF.toInt()
    private val WHITE_2 = 0xFFE8F2EE.toInt()

    // Tint layer above the velvet. Dark mode: a light wash of the theme's colour. White mode: a whitish
    // wash of it. Default and Liquid glass keep the plain velvet (no wash in dark mode).
    fun overlay(c: Context): Int {
        val dark = Ui.dark(c)
        val t = Themes.themed(c)
        if (dark) {
            if (t == null || t.glass) return 0
            return (20 shl 24) or (t.lyric and 0xFFFFFF)
        }
        val wash = if (t == null || t.glass) Color.WHITE else Gfx.lerpColor(Color.WHITE, Themes.lightOf(Themes.index(c)).lyric, 0.4f)
        return (168 shl 24) or (wash and 0xFFFFFF)
    }

    fun colours(c: Context): Pair<Int, Int> {
        val dark = Ui.dark(c)
        val t = Themes.themed(c)
        if (t == null) return if (dark) Pair(VelvetColors.color1(c), VelvetColors.color2(c)) else Pair(WHITE_1, WHITE_2)
        if (t.glass) return if (dark) Pair(VelvetColors.DEFAULT_1, VelvetColors.DEFAULT_2) else Pair(WHITE_1, WHITE_2)
        if (dark) return Pair(Gfx.lerpColor(t.bg, t.lyric, 0.38f), Gfx.lerpColor(t.bg, t.lyric2, 0.22f))
        val l = Themes.lightOf(Themes.index(c))
        return Pair(Gfx.lerpColor(Color.WHITE, l.lyric, 0.7f), Gfx.lerpColor(Color.WHITE, l.lyric2, 0.5f))
    }
}

// Base for the app's pages. In Liquid glass card style the page sits on the same animated velvet
// background as the main screen, and glass panels on the page sample it.
open class GlassActivity : Activity() {
    override fun setContentView(view: View) {
        if (Style.prefs(this).getInt("cardStyle", 0) != 0) {
            super.setContentView(view)
            return
        }
        val velvet = LiquidVelvetBackground(this).apply {
            val (v1, v2) = VelvetTheme.colours(this@GlassActivity)
            color1 = v1
            color2 = v2
        }
        view.background = null
        val stage = FrameLayout(this)
        stage.addView(velvet, FrameLayout.LayoutParams(-1, -1))
        stage.addView(android.view.View(this).apply { setBackgroundColor(VelvetTheme.overlay(this@GlassActivity)) }, FrameLayout.LayoutParams(-1, -1))
        stage.addView(view, FrameLayout.LayoutParams(-1, -1))
        GlassKit.velvetHost = velvet
        super.setContentView(stage)
    }
}
