package com.yolomedia.ui.widgets

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Custom iOS-style segmented control. Draws a rounded "pill" indicator that
 * slides between segments with a spring-ish interpolator.
 */
class SegmentedControl @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val indicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outerRect = RectF()
    private val indicatorRect = RectF()
    private var indicatorX = 0f
    private var selected = 0
    private var count = 0
    private var onSelected: ((Int, View) -> Unit)? = null

    init {
        setWillNotDraw(false)
        addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        setPadding(6.dp(), 6.dp(), 6.dp(), 6.dp())
        minimumHeight = 44.dp()
    }

    fun setItems(titles: List<String>, selected: Int = 0, onSelected: (Int, View) -> Unit) {
        row.removeAllViews()
        count = titles.size
        this.onSelected = onSelected
        titles.forEachIndexed { i, title ->
            val tv = TextView(context).apply {
                text = title
                gravity = Gravity.CENTER
                setPadding(10.dp(), 8.dp(), 10.dp(), 8.dp())
                textSize = 14f
                isClickable = true; isFocusable = true
                setOnClickListener {
                    select(i)
                    onSelected(i, this)
                }
            }
            row.addView(tv, LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
        this.selected = selected
        post { refreshTint(); updateIndicator(false) }
    }

    fun select(index: Int) {
        if (index == selected || index !in 0 until count) return
        selected = index
        refreshTint()
        updateIndicator(true)
    }

    private fun refreshTint() {
        for (i in 0 until row.childCount) {
            val tv = row.getChildAt(i) as? TextView ?: continue
            tv.alpha = if (i == selected) 1f else 0.55f
            tv.setTypeface(tv.typeface, if (i == selected) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        outerRect.set(0f, 0f, w.toFloat(), h.toFloat())
        updateIndicator(false)
    }

    override fun onDraw(canvas: Canvas) {
        val night = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        bgPaint.color = if (night) 0xFF16203A.toInt() else 0xFFEFF2F8.toInt()
        canvas.drawRoundRect(outerRect, 20.dp().toFloat(), 20.dp().toFloat(), bgPaint)
        indicatorPaint.color = if (night) 0xFF2F80ED.toInt() else 0xFFFFFFFF.toInt()
        canvas.drawRoundRect(indicatorRect, 16.dp().toFloat(), 16.dp().toFloat(), indicatorPaint)
    }

    private var anim: ValueAnimator? = null

    private fun updateIndicator(animated: Boolean) {
        if (count == 0 || width == 0) return
        val pad = paddingLeft.toFloat()
        val segW = (width - pad * 2) / count
        val targetX = pad + segW * selected
        val top = paddingTop.toFloat()
        val bottom = (height - paddingBottom).toFloat()
        if (!animated) {
            indicatorX = targetX
            indicatorRect.set(indicatorX, top, indicatorX + segW, bottom)
            invalidate(); return
        }
        anim?.cancel()
        anim = ValueAnimator.ofFloat(indicatorX, targetX).apply {
            duration = 260
            interpolator = android.view.animation.OvershootInterpolator(1.1f)
            addUpdateListener {
                indicatorX = it.animatedValue as Float
                indicatorRect.set(indicatorX, top, indicatorX + segW, bottom)
                invalidate()
            }
            start()
        }
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
}
