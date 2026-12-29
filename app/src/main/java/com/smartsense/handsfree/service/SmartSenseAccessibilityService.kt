package com.smartsense.handsfree.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.graphics.Path
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.smartsense.handsfree.SmartSenseApp
import com.smartsense.handsfree.data.model.ScrollDirection

/**
 * Android AccessibilityService enabling hands-free smooth scrolling and global navigation
 * actions inside compatible apps (YouTube, Instagram, Facebook, Chrome, PDF readers, etc.).
 * Never captures or uploads screen content.
 */
class SmartSenseAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        runCatching { SmartSenseApp.instance.orchestrator.refreshPermissions() }
        Log.i(TAG, "SmartSenseAccessibilityService connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString() ?: return
            // Ignore soft keyboards so active target app doesn't flicker while typing
            if (isIgnoredKeyboardPackage(pkg)) return
            runCatching {
                SmartSenseApp.instance.orchestrator.onForegroundPackageChanged(pkg)
            }
        }
    }

    private fun isIgnoredKeyboardPackage(pkg: String): Boolean {
        return pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("gboard", ignoreCase = true) ||
            pkg.contains("swiftkey", ignoreCase = true) ||
            pkg == "com.android.vending.billing"
    }

    override fun onKeyEvent(event: android.view.KeyEvent?): Boolean {
        if (event == null) return false
        val orchestrator = runCatching { SmartSenseApp.instance.orchestrator }.getOrNull() ?: return false
        if (!orchestrator.uiState.value.settings.earphone.enabled) return false
        return orchestrator.earphoneController.handleKeyEvent(event, sourceTag = "Accessibility")
    }

    override fun onInterrupt() {
        Log.w(TAG, "SmartSenseAccessibilityService interrupted")
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        runCatching { SmartSenseApp.instance.orchestrator.refreshPermissions() }
        super.onDestroy()
    }

    fun performSmoothScroll(
        direction: ScrollDirection,
        distanceRatio: Float,
        durationMs: Long
    ) {
        val pm = getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        if (pm != null && !pm.isInteractive) return

        val dm = resources.displayMetrics
        val width = dm.widthPixels.toFloat()
        val height = dm.heightPixels.toFloat()
        if (width <= 0f || height <= 0f) {
            fallbackNodeScroll(direction)
            return
        }

        val x = width * 0.50f
        val swipeDistance = (height * distanceRatio).coerceIn(height * 0.10f, height * 0.56f)

        val startY: Float
        val endY: Float
        if (direction == ScrollDirection.DOWN) {
            // Drag finger upward to scroll content downward
            startY = (height * 0.50f + swipeDistance * 0.5f).coerceAtMost(height * 0.84f)
            endY = (height * 0.50f - swipeDistance * 0.5f).coerceAtLeast(height * 0.16f)
        } else {
            // Drag finger downward to scroll content upward
            startY = (height * 0.50f - swipeDistance * 0.5f).coerceAtLeast(height * 0.16f)
            endY = (height * 0.50f + swipeDistance * 0.5f).coerceAtMost(height * 0.84f)
        }

        val path = Path().apply {
            moveTo(x, startY)
            // Gentle quadratic curve produces smoother fling deceleration than rigid linear strokes
            val midY = (startY + endY) * 0.5f
            quadTo(x + 2f, midY, x, endY)
        }

        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(140L, 650L))
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCancelled(gestureDescription: GestureDescription?) {
                // Do NOT fallback-scroll when cancelled by user touch or app switch; let the user stay in control.
                Log.d(TAG, "Scroll gesture cancelled (user touch or transition)")
            }
        }, null)

        if (!dispatched) {
            fallbackNodeScroll(direction)
        }
    }

    private fun fallbackNodeScroll(direction: ScrollDirection): Boolean {
        val root = rootInActiveWindow ?: return false
        val scrollable = findScrollableNode(root) ?: return false
        val action = if (direction == ScrollDirection.DOWN) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        return scrollable.performAction(action)
    }

    private fun findScrollableNode(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val found = findScrollableNode(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    fun performGlobalActionBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun performGlobalActionHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
    fun performGlobalActionRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun performGlobalActionNotifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    companion object {
        private const val TAG = "SmartSenseA11y"

        @Volatile
        var instance: SmartSenseAccessibilityService? = null
            private set

        fun isEnabled(context: Context): Boolean {
            if (instance != null) return true
            val expected = ComponentName(context, SmartSenseAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val splitter = TextUtils.SimpleStringSplitter(':')
            splitter.setString(enabledServices)
            while (splitter.hasNext()) {
                val componentName = ComponentName.unflattenFromString(splitter.next())
                if (componentName != null && componentName == expected) return true
            }
            return false
        }
    }
}
