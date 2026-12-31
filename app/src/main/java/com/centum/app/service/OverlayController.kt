package com.centum.app.service

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.centum.app.core.Money
import com.centum.app.ui.EmergencyReasonActivity

/**
 * 全屏拦截弹窗：TYPE_APPLICATION_OVERLAY 直接挂在 WindowManager 上。
 * 不走后台 startActivity（Android 10+ 会被静默丢弃），不加 FLAG_LAYOUT_NO_LIMITS（Android 12 会拦触摸），
 * 不加 FLAG_DIM_BEHIND（Android 12+ 无效）。
 */
object OverlayController {
    private val main = Handler(Looper.getMainLooper())
    private var rootView: View? = null
    private var wmRef: WindowManager? = null

    fun isShowing(): Boolean = rootView != null

    fun show(context: Context, spentFen: Int, limitFen: Int, canEmergency: Boolean) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            main.post { show(context, spentFen, limitFen, canEmergency) }
            return
        }
        if (rootView != null) return
        val app = context.applicationContext
        if (!Settings.canDrawOverlays(app)) return
        val wm = app.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dark = (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        val ink = if (dark) 0xFFF2F2F2.toInt() else 0xFF0A0A0A.toInt()
        val sub = if (dark) 0xFF8E939B.toInt() else 0xFF8A8F98.toInt()
        val cardBg = if (dark) 0xFF1A1C1F.toInt() else 0xFFFFFFFF.toInt()
        val danger = if (dark) 0xFFF07A70.toInt() else 0xFFC93B31.toInt()
        val btnBg = if (dark) 0xFFF2F2F2.toInt() else 0xFF0A0A0A.toInt()
        val btnInk = if (dark) 0xFF0A0A0A.toInt() else 0xFFFFFFFF.toInt()

        val scrim = FrameLayout(app).apply {
            setBackgroundColor(Color.argb(0xE8, 0x0B, 0x0B, 0x0C))
            isClickable = true
        }
        val wrapper = FrameLayout(app).apply {
            setPadding(app.dp(24), app.dp(24), app.dp(24), app.dp(24))
        }
        val card = LinearLayout(app).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                cornerRadius = app.dp(30).toFloat()
                setColor(cardBg)
            }
            setPadding(app.dp(24), app.dp(30), app.dp(24), app.dp(20))
        }

        card.addView(TextView(app).apply {
            text = "本月限额已用完"
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(ink)
            gravity = Gravity.CENTER
        })
        card.addView(TextView(app).apply {
            text = "不能再花了"
            textSize = 34f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(danger)
            gravity = Gravity.CENTER
            setPadding(0, app.dp(6), 0, 0)
        })
        card.addView(TextView(app).apply {
            text = "已花 ${Money.symbol(spentFen)}   限额 ${Money.symbol(limitFen)}"
            textSize = 14f
            setTextColor(sub)
            gravity = Gravity.CENTER
            setPadding(0, app.dp(10), 0, 0)
        })

        val ok = TextView(app).apply {
            text = "我知道了"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(btnInk)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = app.dp(22).toFloat()
                setColor(btnBg)
            }
            setPadding(app.dp(18), app.dp(15), app.dp(18), app.dp(15))
            isClickable = true
            setOnClickListener { dismiss() }
        }
        card.addView(
            ok,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = app.dp(22) },
        )

        val hold = HoldButton(app).apply {
            label = if (canEmergency) "长按 10 秒 紧急放行" else "本月放行机会已用完"
            armed = canEmergency
            darkTheme = dark
            onComplete = {
                vibrate(app, longArrayOf(0, 120, 60, 220))
                dismiss()
                runCatching {
                    app.startActivity(
                        Intent(app, EmergencyReasonActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        },
                    )
                }
            }
        }
        card.addView(
            hold,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                app.dp(56),
            ).apply { topMargin = app.dp(12) },
        )

        card.addView(TextView(app).apply {
            text = if (canEmergency) "每月只有 1 次 长按后填理由 这笔会标红" else "下个月 1 号恢复 1 次"
            textSize = 11.5f
            setTextColor(sub)
            gravity = Gravity.CENTER
            setPadding(0, app.dp(8), 0, 0)
        })

        wrapper.addView(
            card,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            ),
        )
        scrim.addView(wrapper)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.CENTER
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        runCatching {
            wm.addView(scrim, params)
            rootView = scrim
            wmRef = wm
        }.onSuccess {
            vibrate(app)
        }.onFailure {
            rootView = null
            wmRef = null
        }
    }

    /** 拦截弹窗震动：两短一长，放行长按完成再补两下 */
    fun vibrate(context: Context, pattern: LongArray = longArrayOf(0, 160, 90, 160, 90, 280)) {
        runCatching {
            val v: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        }
    }

    fun dismiss() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            main.post { dismiss() }
            return
        }
        val v = rootView ?: return
        rootView = null
        runCatching { wmRef?.removeViewImmediate(v) }
        wmRef = null
    }
}

private fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
