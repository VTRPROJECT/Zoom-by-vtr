package com.example.zoombuild

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.LinearLayout
import android.widget.TextView

class ZoomAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private var overlay: View? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        showOverlay()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        removeOverlay()
        super.onDestroy()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun roundBg(color: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(14).toFloat()
        setColor(color)
    }

    private fun makeButton(label: String, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = roundBg(Color.argb(190, 30, 30, 30))
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48)).apply { topMargin = dp(6) }
            setOnClickListener { onClick() }
        }

    private fun showOverlay() {
        if (overlay != null) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(12)
            y = dp(120)
        }

        val handle = TextView(this).apply {
            text = "\u2630"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = roundBg(Color.argb(190, 60, 60, 60))
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(32))
        }
        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f
        handle.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = e.rawX
                    touchY = e.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (e.rawX - touchX).toInt()
                    params.y = startY + (e.rawY - touchY).toInt()
                    wm.updateViewLayout(container, params)
                    true
                }
                else -> false
            }
        }

        container.addView(handle)
        container.addView(makeButton("+") { pinch(zoomIn = true) })
        container.addView(makeButton("\u2212") { pinch(zoomIn = false) })

        wm.addView(container, params)
        overlay = container
    }

    private fun removeOverlay() {
        overlay?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
            }
        }
        overlay = null
    }

    private fun pinch(zoomIn: Boolean) {
        val prefs = getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
        val travelPct = prefs.getInt(MainActivity.KEY_TRAVEL, 25)
        val durationMs = prefs.getInt(MainActivity.KEY_DURATION, 250).toLong()
        val invert = prefs.getBoolean(MainActivity.KEY_INVERT, false)

        val dm = resources.displayMetrics
        val cx = dm.widthPixels / 2f
        val cy = dm.heightPixels / 2f
        val base = minOf(dm.widthPixels, dm.heightPixels).toFloat()

        val near = base * 0.06f
        val far = near + base * (travelPct / 100f)

        val spread = if (invert) !zoomIn else zoomIn
        val startD = if (spread) near else far
        val endD = if (spread) far else near

        val left = Path().apply {
            moveTo(cx - startD, cy)
            lineTo(cx - endD, cy)
        }
        val right = Path().apply {
            moveTo(cx + startD, cy)
            lineTo(cx + endD, cy)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(left, 0, durationMs))
            .addStroke(GestureDescription.StrokeDescription(right, 0, durationMs))
            .build()

        dispatchGesture(gesture, null, null)
    }
}
