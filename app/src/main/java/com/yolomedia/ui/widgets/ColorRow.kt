package com.yolomedia.ui.widgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout

/** Horizontal row of accent-color swatches. */
class ColorRow @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    init {
        orientation = HORIZONTAL
        val p = (16 * resources.displayMetrics.density).toInt()
        setPadding(p, 0, p, 0)
    }

    fun setColors(colors: IntArray, selected: Int, onPick: (Int) -> Unit) {
        removeAllViews()
        colors.forEach { color ->
            val swatch = Swatch(context, color, color == selected) {
                onPick(color)
                setColors(colors, color, onPick)
            }
            val size = (40 * resources.displayMetrics.density).toInt()
            val lp = LayoutParams(size, size)
            lp.marginEnd = (10 * resources.displayMetrics.density).toInt()
            addView(swatch, lp)
        }
    }

    private class Swatch(
        context: Context,
        val color: Int,
        val selected: Boolean,
        val onClick: () -> Unit
    ) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f * resources.displayMetrics.density
        }
        init {
            isClickable = true; isFocusable = true
            setOnClickListener { onClick() }
        }
        override fun onDraw(canvas: Canvas) {
            paint.color = color
            val r = (minOf(width, height) / 2f) - 4f
            canvas.drawCircle(width / 2f, height / 2f, r, paint)
            if (selected) {
                ring.color = color
                canvas.drawCircle(width / 2f, height / 2f, r + 2f, ring)
            }
        }
    }
}
