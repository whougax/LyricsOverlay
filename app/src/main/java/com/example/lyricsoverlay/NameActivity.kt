package com.example.lyricsoverlay

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

// First page after permissions. Same animated velvet and theme tint as the main screen.
class NameActivity : Activity() {
    private fun d(v: Int) = Ui.dp(this, v)

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Ui.applyWindow(this)
        val dark = Ui.dark(this)
        val ink = Ui.fg(this)
        val accent = Themes.themed(this)?.lyric ?: Color.rgb(120, 200, 255)
        val onAccent = if (Color.red(accent) * 0.3f + Color.green(accent) * 0.59f + Color.blue(accent) * 0.11f > 140f) Color.BLACK else Color.WHITE

        val frame = FrameLayout(this)
        val velvet = LiquidVelvetBackground(this).apply {
            val (v1, v2) = VelvetTheme.colours(this@NameActivity)
            color1 = v1
            color2 = v2
        }
        frame.addView(velvet, FrameLayout.LayoutParams(-1, -1))
        frame.addView(View(this).apply { setBackgroundColor(VelvetTheme.overlay(this@NameActivity)) },
            FrameLayout.LayoutParams(-1, -1))

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(d(28), d(130), d(28), d(40))
        }
        col.addView(TextView(this).apply {
            text = "What's your name?"
            textSize = 30f
            setTextColor(ink)
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
        })
        col.addView(TextView(this).apply {
            text = "Your songs, lyrics and settings are saved under this name."
            textSize = 15f
            setTextColor(Color.argb(180, Color.red(ink), Color.green(ink), Color.blue(ink)))
            gravity = Gravity.CENTER
            setPadding(0, d(10), 0, d(28))
        }, LinearLayout.LayoutParams(-1, -2))

        val name = EditText(this).apply {
            hint = "Your name"
            setHintTextColor(Color.argb(140, Color.red(ink), Color.green(ink), Color.blue(ink)))
            setTextColor(ink)
            textSize = 18f
            setSingleLine(true)
            gravity = Gravity.CENTER
            setPadding(d(18), d(14), d(18), d(14))
            background = GradientDrawable().apply {
                cornerRadius = d(16).toFloat()
                setColor(Color.argb(if (dark) 45 else 100, 255, 255, 255))
                setStroke(d(1), Color.argb(110, 255, 255, 255))
            }
        }
        col.addView(name, LinearLayout.LayoutParams(-1, -2))

        val go = TextView(this).apply {
            text = "Continue"
            textSize = 17f
            setTextColor(onAccent)
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, d(15), 0, d(15))
            background = GradientDrawable().apply {
                cornerRadius = d(16).toFloat()
                setColor(accent)
            }
            setOnClickListener {
                val n = name.text.toString().trim()
                if (n.isEmpty()) {
                    name.error = "Type your name"
                    return@setOnClickListener
                }
                Style.prefs(this@NameActivity).edit().putString("user_name", n).apply()
                startActivity(Intent(this@NameActivity, MainActivity::class.java))
                finish()
            }
        }
        col.addView(go, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(18) })

        frame.addView(col, FrameLayout.LayoutParams(-1, -1))
        setContentView(frame)
    }
}
