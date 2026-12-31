package com.example.lyricsoverlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.roundToInt

// Floating capsule dock (RoundedCornerShape(50)) with a gliding spring selection pill.
// Supports tap and drag/scrub; snaps to nearest tab on release.
class CapsuleDockView(
    c: Context,
    private val labels: List<String>,
    private val onClick: (Int) -> Unit
) : LinearLayout(c) {

    private val dens = c.resources.displayMetrics.density
    private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val specularPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Spring state for the selection pill.
    private var pillX = 0f
    private var pillWidth = 0f
    private var targetIndex = 0
    private var currentIndex = 0
    private var isDragging = false
    private var dragStartX = 0f
    private var dragStartPillX = 0f

    // Spring physics constants.
    private val dampingRatio = 0.72f
    private val stiffness = 380f
    private var velocity = 0f
    private var springRunning = false
    private var lastFrameTime = 0L

    private val tabViews = mutableListOf<TextView>()
    private var tabWidth = 0f

    init {
        orientation = HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        setWillNotDraw(false)
        setPadding((10 * dens).toInt(), (12 * dens).toInt(), (10 * dens).toInt(), (12 * dens).toInt())

        labels.forEachIndexed { i, label ->
            val tv = TextView(c).apply {
                text = label
                textSize = 15f
                gravity = android.view.Gravity.CENTER
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(Ui.fg(c))
                setPadding(0, (12 * dens).toInt(), 0, (12 * dens).toInt())
                Ui.press(this)
                setOnClickListener { selectTab(i) }
            }
            tabViews.add(tv)
            addView(tv, LinearLayout.LayoutParams(0, -2, 1f))
        }

        post {
            tabWidth = (width - paddingLeft - paddingRight).toFloat() / labels.size
            pillWidth = tabWidth * 0.85f
            pillX = paddingLeft + (currentIndex * tabWidth) + (tabWidth - pillWidth) / 2f
            invalidate()
        }
    }

    private fun selectTab(index: Int) {
        if (index == currentIndex && !isDragging) return
        currentIndex = index
        targetIndex = index
        startSpring()
        onClick(index)
    }

    private fun startSpring() {
        if (springRunning) return
        springRunning = true
        lastFrameTime = System.currentTimeMillis()
        post(springRunnable)
    }

    private val springRunnable = object : Runnable {
        override fun run() {
            if (!springRunning) return
            val now = System.currentTimeMillis()
            val dt = ((now - lastFrameTime) / 1000f).coerceIn(0.001f, 0.05f)
            lastFrameTime = now

            val targetX = paddingLeft + (targetIndex * tabWidth) + (tabWidth - pillWidth) / 2f
            val displacement = targetX - pillX
            val springForce = -stiffness * displacement
            val dampingForce = -dampingRatio * 2 * kotlin.math.sqrt(stiffness) * velocity
            val acceleration = springForce + dampingForce
            velocity += acceleration * dt
            pillX += velocity * dt

            // Stretch/morph while moving.
            val stretch = (velocity / 800f).coerceIn(-0.15f, 0.15f)

            if (abs(displacement) < 0.5f && abs(velocity) < 0.5f) {
                pillX = targetX
                velocity = 0f
                springRunning = false
                invalidate()
                return
            }

            invalidate()
            post(this)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || tabWidth <= 0f) return

        val dark = Ui.dark(context)
        val pillH = h * 0.75f
        val pillY = (h - pillH) / 2f

        // Stretch factor based on velocity.
        val stretch = if (springRunning) (velocity / 800f).coerceIn(-0.15f, 0.15f) else 0f
        val stretchW = pillWidth * (1f + abs(stretch))
        val stretchX = pillX - (stretchW - pillWidth) / 2f

        // Draw the selection pill with glass effect.
        val pillRect = android.graphics.RectF(stretchX, pillY, stretchX + stretchW, pillY + pillH)
        val cornerR = pillH / 2f

        // Glass fill.
        pillPaint.shader = LinearGradient(
            pillRect.left, pillRect.top, pillRect.right, pillRect.bottom,
            if (dark) intArrayOf(Color.argb(120, 255, 255, 255), Color.argb(60, 255, 255, 255))
            else intArrayOf(Color.argb(180, 255, 255, 255), Color.argb(100, 255, 255, 255)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(pillRect, cornerR, cornerR, pillPaint)
        pillPaint.shader = null

        // Specular rim — top-left to bottom-right gradient.
        rimPaint.style = Paint.Style.STROKE
        rimPaint.strokeWidth = 1.5f * dens
        rimPaint.shader = LinearGradient(
            pillRect.left, pillRect.top, pillRect.right, pillRect.bottom,
            if (dark) intArrayOf(Color.argb(220, 255, 255, 255), Color.argb(40, 255, 255, 255))
            else intArrayOf(Color.argb(240, 255, 255, 255), Color.argb(60, 255, 255, 255)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(pillRect, cornerR, cornerR, rimPaint)
        rimPaint.shader = null
        rimPaint.style = Paint.Style.FILL

        // Top-left specular glint.
        specularPaint.shader = LinearGradient(
            pillRect.left, pillRect.top, pillRect.left + pillRect.width() * 0.4f, pillRect.top + pillRect.height() * 0.4f,
            intArrayOf(Color.argb(160, 255, 255, 255), Color.argb(0, 255, 255, 255)),
            floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(pillRect, cornerR, cornerR, specularPaint)
        specularPaint.shader = null

        // Inner glow.
        specularPaint.color = Color.argb(if (dark) 40 else 60, 255, 255, 255)
        specularPaint.style = Paint.Style.FILL
        canvas.drawRoundRect(
            android.graphics.RectF(pillRect.left + 2f * dens, pillRect.top + 2f * dens,
                pillRect.right - 2f * dens, pillRect.bottom - 2f * dens),
            cornerR - 2f * dens, cornerR - 2f * dens, specularPaint
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isDragging = true
                dragStartX = event.x
                dragStartPillX = pillX
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging) {
                    val dx = event.x - dragStartX
                    pillX = (dragStartPillX + dx).coerceIn(
                        paddingLeft.toFloat(),
                        width - paddingRight - pillWidth
                    )
                    // Determine nearest tab.
                    val nearestIndex = ((pillX - paddingLeft + pillWidth / 2f) / tabWidth)
                        .toInt().coerceIn(0, labels.size - 1)
                    if (nearestIndex != targetIndex) {
                        targetIndex = nearestIndex
                    }
                    invalidate()
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isDragging) {
                    isDragging = false
                    // Snap to nearest tab.
                    val nearestIndex = ((pillX - paddingLeft + pillWidth / 2f) / tabWidth)
                        .toInt().coerceIn(0, labels.size - 1)
                    currentIndex = nearestIndex
                    targetIndex = nearestIndex
                    startSpring()
                    onClick(nearestIndex)
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    fun setSelectedIndex(index: Int) {
        currentIndex = index
        targetIndex = index
        if (tabWidth > 0f) {
            pillX = paddingLeft + (index * tabWidth) + (tabWidth - pillWidth) / 2f
            invalidate()
        }
    }
}