package com.centum.app.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View

/** 长按 10 秒的进度按钮：进度走满才触发 onComplete，松手回弹。 */
class HoldButton(context: Context) : View(context) {
    var label: String = ""
    var armed: Boolean = true
    var darkTheme: Boolean = false
    var onComplete: (() -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = 15f * density
    }
    private val rect = RectF()
    private var progress = 0f
    private var startAt = 0L
    private var fired = false

    private val ticker = object : Runnable {
        override fun run() {
            val p = ((SystemClock.uptimeMillis() - startAt) / HOLD_MS).coerceIn(0f, 1f)
            progress = p
            invalidate()
            if (p >= 1f) {
                if (!fired) {
                    fired = true
                    performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onComplete?.invoke()
                }
            } else {
                postDelayed(this, 16)
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        val r = height / 2f
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        bgPaint.color = if (darkTheme) 0x1FFFFFFF else 0x12000000
        canvas.drawRoundRect(rect, r, r, bgPaint)
        if (armed && progress > 0f) {
            fillPaint.color = if (darkTheme) 0xFF4CC38A.toInt() else 0xFF2F9F68.toInt()
            canvas.save()
            canvas.clipRect(0f, 0f, width * progress, height.toFloat())
            canvas.drawRoundRect(rect, r, r, fillPaint)
            canvas.restore()
        }
        textPaint.color = when {
            !armed -> if (darkTheme) 0xFF8E939B.toInt() else 0xFF8A8F98.toInt()
            progress > 0.5f -> 0xFFFFFFFF.toInt()
            else -> if (darkTheme) 0xFFF2F2F2.toInt() else 0xFF0A0A0A.toInt()
        }
        val baseline = height / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, width / 2f, baseline, textPaint)
        if (progress > 0f && progress < 1f) invalidate()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!armed) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                fired = false
                startAt = SystemClock.uptimeMillis()
                progress = 0f
                removeCallbacks(ticker)
                postOnAnimation(ticker)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(ticker)
                if (!fired) {
                    progress = 0f
                    invalidate()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    companion object {
        const val HOLD_MS = 10_000f
    }
}
