package com.yolomedia.ui.widgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.core.content.res.use
import com.yolomedia.R

/**
 * A custom frosted-glass panel. Unlike Material's CardView, this is a pure
 * [FrameLayout] that paints its own rounded background with:
 *   - translucent fill (frosted tint)
 *   - soft inner highlight (gives the "liquid glass" look)
 *   - 1dp crisp stroke
 *   - subtle drop shadow via elevation (optional)
 *
 * Works on Android 8+. Blur sampling is cheap because we rely on the host
 * window's translucency rather than per-frame renderscript.
 */
class GlassPanel @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val clipPath = Path()
    private val rect = RectF()

    private var cornerRadius: Float = 24f.dp()
    private var tintColor: Int = 0x66FFFFFF
    private var strokeColor: Int = 0x33FFFFFF
    private var strokeWidthPx: Float = 1f.dp()
    private var drawShadow: Boolean = true

    init {
        context.obtainStyledAttributes(attrs, R.styleable.GlassPanel).use { a ->
            cornerRadius = a.getDimension(R.styleable.GlassPanel_glassCornerRadius, cornerRadius)
            tintColor = a.getColor(R.styleable.GlassPanel_glassTintColor, resolveDefaultTint())
            strokeColor = a.getColor(R.styleable.GlassPanel_glassStrokeColor, resolveDefaultStroke())
            strokeWidthPx = a.getDimension(R.styleable.GlassPanel_glassStrokeWidth, strokeWidthPx)
            drawShadow = a.getBoolean(R.styleable.GlassPanel_glassElevationShadow, true)
        }
        setWillNotDraw(false)
        setLayerType(LAYER_TYPE_HARDWARE, null)
        if (drawShadow) elevation = 6f.dp()
    }

    fun setTintColor(color: Int) { tintColor = color; invalidate() }
    fun setCornerRadius(radiusDp: Float) { cornerRadius = radiusDp.dp(); invalidate() }

    private fun resolveDefaultTint(): Int {
        val night = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        return if (night) 0xB3111A33.toInt() else 0xCCFFFFFF.toInt()
    }

    private fun resolveDefaultStroke(): Int {
        val night = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        return if (night) 0x33A5C2FF else 0x33FFFFFF
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rect.set(0f, 0f, w.toFloat(), h.toFloat())
        clipPath.reset()
        clipPath.addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
        highlightPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(0x40FFFFFF, 0x10FFFFFF, 0x00FFFFFF),
            floatArrayOf(0f, 0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        outlineProvider = object : android.view.ViewOutlineProvider() {
            override fun getOutline(view: android.view.View, outline: android.graphics.Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, cornerRadius)
            }
        }
        clipToOutline = true
    }

    override fun dispatchDraw(canvas: Canvas) {
        // fill
        fillPaint.color = tintColor
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)
        // top highlight sheen
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, highlightPaint)
        // children
        super.dispatchDraw(canvas)
        // stroke on top so it stays crisp
        strokePaint.color = strokeColor
        strokePaint.strokeWidth = strokeWidthPx
        val inset = strokeWidthPx / 2f
        canvas.drawRoundRect(
            rect.left + inset, rect.top + inset,
            rect.right - inset, rect.bottom - inset,
            cornerRadius - inset, cornerRadius - inset, strokePaint
        )
    }

    private fun Float.dp(): Float = this * resources.displayMetrics.density
}
