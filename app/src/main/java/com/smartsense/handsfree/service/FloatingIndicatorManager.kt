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
 * Compact draggable floating control pill shown over other apps.
 * Includes live tracking status, a one-tap Pause/Resume toggle, and a bright red Stop button
 * so the user can always halt scrolling immediately from inside any app.
 */
class FloatingIndicatorManager(
    private val context: Context,
    private val onTapTogglePause: () -> Unit,
    private val onTapStop: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var containerView: LinearLayout? = null
    private var labelView: TextView? = null
    private var toggleBtnView: TextView? = null
    private var dotView: View? = null
    private var isShowing = false

    fun show(text: String, isScrolling: Boolean) {
        if (!Settings.canDrawOverlays(context)) return
        mainHandler.post {
            if (isShowing) {
                applyState(text, isScrolling)
                return@post
            }
            val density = context.resources.displayMetrics.density
            val root = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val hPad = (10 * density).toInt()
                val vPad = (6 * density).toInt()
                setPadding(hPad, vPad, hPad, vPad)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 24 * density
                    setColor(Color.parseColor("#EB0B1830"))
                    setStroke((1.5f * density).toInt(), Color.parseColor("#18E076"))
                }
                elevation = 10 * density
            }

            val dot = View(context).apply {
                val size = (8 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = (6 * density).toInt()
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
                setPadding(0, 0, (8 * density).toInt(), 0)
            }

            val toggleBtn = TextView(context).apply {
                this.text = if (isScrolling) "⏸" else "▶"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                gravity = Gravity.CENTER
                val sz = (26 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                    marginEnd = (5 * density).toInt()
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#1976FF"))
                }
                setOnClickListener { onTapTogglePause() }
            }

            val stopBtn = TextView(context).apply {
                this.text = "■"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                gravity = Gravity.CENTER
                val sz = (26 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(sz, sz)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#FF4550"))
                }
                setOnClickListener { onTapStop() }
            }

            root.addView(dot)
            root.addView(tv)
            root.addView(toggleBtn)
            root.addView(stopBtn)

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
                x = (14 * density).toInt()
                y = (120 * density).toInt()
            }

            attachDragListener(tv, root, lp)

            runCatching {
                windowManager.addView(root, lp)
                containerView = root
                labelView = tv
                toggleBtnView = toggleBtn
                dotView = dot
                isShowing = true
                applyState(text, isScrolling)
            }
        }
    }

    private fun applyState(text: String, isScrolling: Boolean) {
        labelView?.text = text
        toggleBtnView?.text = if (isScrolling) "⏸" else "▶"
        (dotView?.background as? GradientDrawable)?.setColor(
            Color.parseColor(if (isScrolling) "#18E076" else "#FFB52E")
        )
    }

    fun hide() {
        mainHandler.post {
            if (!isShowing) return@post
            runCatching {
                containerView?.let { windowManager.removeView(it) }
            }
            containerView = null
            labelView = null
            toggleBtnView = null
            dotView = null
            isShowing = false
        }
    }

    private fun attachDragListener(handle: View, root: View, lp: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        handle.setOnTouchListener { _, event ->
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
                    runCatching { windowManager.updateViewLayout(root, lp) }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        onTapTogglePause()
                    }
                    true
                }

                else -> false
            }
        }
    }
}
