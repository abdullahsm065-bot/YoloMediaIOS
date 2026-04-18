package com.yolomedia.ui.widgets

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * A single tappable row with an on/off "liquid" toggle. Used throughout
 * Settings instead of Material's SwitchCompat so the look stays consistent.
 */
class SettingRow @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val title = TextView(context).apply {
        textSize = 15f
        setPadding(16.dp(), 0, 16.dp(), 0)
    }
    private val toggle = ToggleView(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(16.dp(), 14.dp(), 16.dp(), 14.dp())
        title.layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        addView(title)
        addView(toggle, LayoutParams(50.dp(), 28.dp()))
        setOnClickListener { toggle.toggle() }
    }

    fun setLabel(text: CharSequence) { title.text = text }

    fun setChecked(checked: Boolean, onChange: (Boolean) -> Unit) {
        toggle.isChecked = checked
        toggle.onChange = onChange
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()

    class ToggleView(context: Context) : android.view.View(context) {
        var isChecked = false
            set(value) { field = value; animTo(if (value) 1f else 0f); invalidate() }
        var onChange: ((Boolean) -> Unit)? = null
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        private val rect = RectF()
        private var progress = 0f

        init {
            isClickable = true; isFocusable = true
            setOnClickListener { toggle() }
        }

        fun toggle() {
            isChecked = !isChecked
            onChange?.invoke(isChecked)
            com.yolomedia.util.Haptics.tap(this)
        }

        private fun animTo(target: Float) {
            ValueAnimator.ofFloat(progress, target).apply {
                duration = 220
                addUpdateListener { progress = it.animatedValue as Float; invalidate() }
                start()
            }
        }

        override fun onDraw(canvas: Canvas) {
            rect.set(0f, 0f, width.toFloat(), height.toFloat())
            val off = 0xFFC7CCD6.toInt()
            val on = 0xFF2F80ED.toInt()
            val r = (rect.height() / 2f)
            bgPaint.color = blend(off, on, progress)
            canvas.drawRoundRect(rect, r, r, bgPaint)
            val thumbR = r - 3f.dp()
            val cx = 3f.dp() + thumbR + (rect.width() - 2 * (3f.dp() + thumbR)) * progress
            canvas.drawCircle(cx, rect.centerY(), thumbR, thumbPaint)
        }

        private fun blend(c0: Int, c1: Int, t: Float): Int {
            val r = ((c0 shr 16 and 0xFF) * (1 - t) + (c1 shr 16 and 0xFF) * t).toInt()
            val g = ((c0 shr 8 and 0xFF) * (1 - t) + (c1 shr 8 and 0xFF) * t).toInt()
            val b = ((c0 and 0xFF) * (1 - t) + (c1 and 0xFF) * t).toInt()
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }

        private fun Float.dp(): Float = this * resources.displayMetrics.density
    }
}
