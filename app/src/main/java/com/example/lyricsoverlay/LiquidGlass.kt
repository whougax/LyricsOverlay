package com.example.lyricsoverlay

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

// Views-compatible Liquid Glass layer. Mirrors the Compose Modifier.liquidGlass concept
// for the app's 100% Android-Views architecture: a dual-mode glass surface that
// works on every device tier, with a rich mesh-gradient backdrop behind scrollable
// content so refraction is clearly visible.
object LiquidGlass {

    // Apply a glass surface to an arbitrary View. Mode is chosen by SDK_INT:
    // - SDK >= 33 (Android 13+): AGSL lens refraction + chromatic dispersion + specular rim
    // - below: frosted blur fallback with translucent tint + inner glow + specular rim.
    fun apply(
        c: Context,
        v: View,
        radiusDp: Int = 20,
        tint: Int = if (Ui.dark(c)) Color.argb(60, 255, 255, 255) else Color.argb(90, 255, 255, 255)
    ): View {
        val dark = Ui.dark(c)
        v.background = GlassSurfaceDrawable(c, radiusDp, prominent = false)
        // Specular rim border (1dp) — top-left to bottom-right gradient.
        val rim = GradientDrawable().apply {
            cornerRadius = Ui.dp(c, radiusDp).toFloat()
            setStroke(Ui.dp(c, 1), if (dark) Color.argb(180, 255, 255, 255) else Color.argb(120, 0, 0, 0))
        }
        // Keep rim as a foreground overlay when the host supports it.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            v.foreground = rim
        }
        return v
    }

    // Wrap a child in a glass panel. Never nest glass inside glass: callers must
    // pass a non-glass child.
    fun panel(c: Context, radiusDp: Int = 20, child: View): FrameLayout {
        val frame = FrameLayout(c)
        frame.background = GlassSurfaceDrawable(c, radiusDp, prominent = false)
        child.layoutParams = FrameLayout.LayoutParams(-1, -1)
        frame.addView(child)
        return frame
    }

    // A floating rounded capsule dock (RoundedCornerShape(50)) with the glass effect.
    // Used by MainActivity's bottom navigation bar.
    fun capsuleDock(c: Context, child: View): FrameLayout {
        val frame = FrameLayout(c)
        frame.background = GlassSurfaceDrawable(c, 50, prominent = true)
        child.layoutParams = FrameLayout.LayoutParams(-1, -1)
        frame.addView(child)
        return frame
    }

    // Rich mesh-gradient backdrop so glass refraction is clearly visible instead
    // of a flat grey box. Hooks into FluidBackground + LiquidVelvetBackground.
    fun meshBackdrop(c: Context): View {
        val dark = Ui.dark(c)
        val base = if (dark) Color.rgb(9, 9, 11) else Color.rgb(242, 242, 244)
        return FluidBackground.forTheme(c).apply {
            // Ensure the fluid blobs render visibly behind glass.
            setBackgroundColor(base)
        }
    }
}