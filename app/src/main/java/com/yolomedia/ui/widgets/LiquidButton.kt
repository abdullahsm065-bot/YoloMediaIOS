package com.yolomedia.ui.widgets

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.res.use
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import com.yolomedia.R

/**
 * A rounded "liquid" push-button. Uses a spring on press-down for a satisfying
 * squishy feel, plus a secondary ripple ring rendered in onDraw (so it works
 * without the Material ripple drawable).
 */
class LiquidButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val rect = RectF()

    private var primary: Boolean = false
    private var ringRadius: Float = 0f
    private var ringAlpha: Float = 0f
    private val cornerRadius = 18f.dp()

    private val scaleAnim = SpringAnimation(this, SpringAnimation.SCALE_X).also {
        it.spring = SpringForce(1f).apply {
            stiffness = SpringForce.STIFFNESS_MEDIUM
            dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
        }
    }
    private val scaleYAnim = SpringAnimation(this, SpringAnimation.SCALE_Y).also {
        it.spring = SpringForce(1f).apply {
            stiffness = SpringForce.STIFFNESS_MEDIUM
            dampingRatio = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
        }
    }

    init {
        context.obtainStyledAttributes(attrs, R.styleable.LiquidButton).use { a ->
            primary = a.getBoolean(R.styleable.LiquidButton_lbPrimary, false)
            a.getString(R.styleable.LiquidButton_lbText)?.let { text = it }
        }
        setPadding(22.dp(), 14.dp(), 22.dp(), 14.dp())
        textSize = 15f
        setTextColor(if (primary) 0xFFFFFFFF.toInt() else 0xFF2F80ED.toInt())
        isClickable = true
        isFocusable = true
        gravity = android.view.Gravity.CENTER
        setWillNotDraw(false)
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rect.set(0f, 0f, w.toFloat(), h.toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        if (primary) {
            bgPaint.color = 0xFF2F80ED.toInt()
        } else {
            val night = (resources.configuration.uiMode and
                android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
            bgPaint.color = if (night) 0x3346A3FF else 0x1A2F80ED
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint)
        if (ringAlpha > 0) {
            ringPaint.color = (ringAlpha * 255).toInt().coerceIn(0, 255) shl 24 or 0x2F80ED
            ringPaint.strokeWidth = 2f.dp()
            canvas.drawCircle(rect.centerX(), rect.centerY(), ringRadius, ringPaint)
        }
        super.onDraw(canvas)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                scaleAnim.cancel(); scaleYAnim.cancel()
                animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start()
                emitRing()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                animate().cancel()
                scaleAnim.animateToFinalPosition(1f)
                scaleYAnim.animateToFinalPosition(1f)
            }
        }
        return super.onTouchEvent(event)
    }

    private fun emitRing() {
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 420
            addUpdateListener {
                val p = it.animatedFraction
                ringRadius = (rect.width().coerceAtLeast(rect.height()) * 0.6f) * p
                ringAlpha = 0.5f * (1f - p)
                invalidate()
            }
            start()
        }
    }

    private fun Float.dp(): Float = this * resources.displayMetrics.density
    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
}
