package com.smartsense.handsfree.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * Displays a compact draggable floating pill indicator over other apps when eye tracking,
 * hand tracking, or continuous scrolling is active (requires SYSTEM_ALERT_WINDOW permission).
 */
class FloatingIndicatorManager(
    private val context: Context,
    private val onTapToggle: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var containerView: LinearLayout? = null
    private var labelView: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var isShowing = false

    fun show(text: String) {
        if (!Settings.canDrawOverlays(context)) return
        mainHandler.post {
            if (isShowing) {
                labelView?.text = text
                return@post
            }
            val density = context.resources.displayMetrics.density
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val hPad = (12 * density).toInt()
                val vPad = (7 * density).toInt()
                setPadding(hPad, vPad, hPad, vPad)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 24 * density
                    setColor(Color.parseColor("#E60B1830"))
                    setStroke((1.5f * density).toInt(), Color.parseColor("#18E076"))
                }
                elevation = 8 * density
            }

            val dot = View(context).apply {
                val size = (8 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = (7 * density).toInt()
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#18E076"))
                }
            }

            val tv = TextView(context).apply {
                this.text = text
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                paint.isFakeBoldText = true
            }

            root.addView(dot)
            root.addView(tv)

            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                x = (16 * density).toInt()
                y = (110 * density).toInt()
            }

            attachDragListener(root, lp)

            runCatching {
                windowManager.addView(root, lp)
                containerView = root
                labelView = tv
                params = lp
                isShowing = true
            }
        }
    }

    fun updateStatus(text: String) {
        if (!isShowing) return
        mainHandler.post { labelView?.text = text }
    }

    fun hide() {
        mainHandler.post {
            if (!isShowing) return@post
            runCatching {
                containerView?.let { windowManager.removeView(it) }
            }
            containerView = null
            labelView = null
            params = null
            isShowing = false
        }
    }

    private fun attachDragListener(view: View, lp: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = lp.x
                    initialY = lp.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (initialTouchX - event.rawX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    lp.x = initialX + dx
                    lp.y = initialY + dy
                    runCatching { windowManager.updateViewLayout(view, lp) }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        onTapToggle()
                    }
                    true
                }

                else -> false
            }
        }
    }
}
