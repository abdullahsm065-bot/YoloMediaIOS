package com.yolomedia.ui.widgets

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.res.use
import com.yolomedia.R
import com.yolomedia.data.model.BottomBarStyle
import com.yolomedia.util.Haptics

/**
 * A fully custom bottom navigation bar with three presentation modes:
 *   - FLOATING: pill-shaped, detached, with large margins.
 *   - COMPACT: edge-to-edge, shorter height, subtle border.
 *   - FIXED: classic fixed bar with opaque surface.
 *
 * Draws its own frosted background, items, and a spring-animated selection
 * indicator — no Material components involved.
 */
class GlassBottomNav @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    data class Item(val iconRes: Int, val title: String)

    var onSelected: ((index: Int) -> Unit)? = null
    private var items: List<Item> = emptyList()
    private var style: BottomBarStyle = BottomBarStyle.FLOATING
    private var accentColor: Int = 0xFF2F80ED.toInt()

    private val itemsRow = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val indicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val indicatorRect = RectF()
    private val clipPath = Path()
    private var selectedIndex = 0
    private var indicatorX = 0f
    private var indicatorAnim: ValueAnimator? = null

    init {
        context.obtainStyledAttributes(attrs, R.styleable.GlassBottomNav).use { a ->
            val e = a.getInt(R.styleable.GlassBottomNav_gnbStyle, 0)
            style = BottomBarStyle.values().getOrElse(e) { BottomBarStyle.FLOATING }
        }
        addView(itemsRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        setWillNotDraw(false)
        applyStyle()
    }

    fun setItems(list: List<Item>, initialIndex: Int = 0) {
        items = list
        itemsRow.removeAllViews()
        list.forEachIndexed { i, item ->
            val v = buildItemView(item, i)
            val lp = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
            itemsRow.addView(v, lp)
        }
        selectedIndex = initialIndex
        post { updateIndicator(animate = false) }
    }

    fun setStyle(newStyle: BottomBarStyle) {
        style = newStyle
        applyStyle()
        post { updateIndicator(animate = true) }
    }

    fun setAccent(color: Int) {
        accentColor = color
        refreshItemTint()
        invalidate()
    }

    fun select(index: Int) {
        if (index == selectedIndex || index !in items.indices) return
        selectedIndex = index
        refreshItemTint()
        updateIndicator(animate = true)
    }

    // --- internals --------------------------------------------------------

    private fun buildItemView(item: Item, index: Int): View {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
        }
        val icon = ImageView(context).apply {
            setImageResource(item.iconRes)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        val iconLp = LinearLayout.LayoutParams(22.dp(), 22.dp())
        wrap.addView(icon, iconLp)
        wrap.setOnClickListener {
            Haptics.tap(it)
            if (selectedIndex != index) {
                selectedIndex = index
                refreshItemTint()
                updateIndicator(animate = true)
                onSelected?.invoke(index)
            }
        }
        return wrap
    }

    private fun refreshItemTint() {
        for (i in 0 until itemsRow.childCount) {
            val group = itemsRow.getChildAt(i) as? LinearLayout ?: continue
            val icon = group.getChildAt(0) as? ImageView ?: continue
            val active = i == selectedIndex
            icon.setColorFilter(if (active) accentColor else 0x88FFFFFF.toInt().muted())
            icon.animate().scaleX(if (active) 1.1f else 1f)
                .scaleY(if (active) 1.1f else 1f).setDuration(180).start()
        }
    }

    private fun Int.muted(): Int {
        val night = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        return if (night) 0xAA9FB1D8.toInt() else 0xFF5A6478.toInt()
    }

    private fun applyStyle() {
        val density = resources.displayMetrics.density
        val lp = layoutParams as? MarginLayoutParams
        when (style) {
            BottomBarStyle.FLOATING -> {
                lp?.setMargins((16 * density).toInt(), 0, (16 * density).toInt(), (18 * density).toInt())
                minimumHeight = (64 * density).toInt()
            }
            BottomBarStyle.COMPACT -> {
                lp?.setMargins(0, 0, 0, 0)
                minimumHeight = (56 * density).toInt()
            }
            BottomBarStyle.FIXED -> {
                lp?.setMargins(0, 0, 0, 0)
                minimumHeight = (72 * density).toInt()
            }
        }
        layoutParams = lp
        invalidate()
        requestLayout()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rect.set(0f, 0f, w.toFloat(), h.toFloat())
        val corner = cornerRadius()
        clipPath.reset()
        clipPath.addRoundRect(rect, corner, corner, Path.Direction.CW)
        outlineProvider = object : android.view.ViewOutlineProvider() {
            override fun getOutline(view: View, outline: android.graphics.Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, corner)
            }
        }
        clipToOutline = true
        elevation = if (style == BottomBarStyle.FLOATING) 14f * resources.displayMetrics.density else 0f
        updateIndicator(animate = false)
    }

    private fun cornerRadius(): Float = when (style) {
        BottomBarStyle.FLOATING -> 34f * resources.displayMetrics.density
        BottomBarStyle.COMPACT -> 0f
        BottomBarStyle.FIXED -> 0f
    }

    override fun draw(canvas: Canvas) {
        val night = (resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        bgPaint.color = when (style) {
            BottomBarStyle.FLOATING -> if (night) 0xCC0F1730.toInt() else 0xE8FFFFFF.toInt()
            BottomBarStyle.COMPACT -> if (night) 0xF00A0F1F.toInt() else 0xF0FFFFFF.toInt()
            BottomBarStyle.FIXED -> if (night) 0xFF0A0F1F.toInt() else 0xFFFFFFFF.toInt()
        }
        val corner = cornerRadius()
        canvas.drawRoundRect(rect, corner, corner, bgPaint)
        // indicator glow
        indicatorPaint.color = (accentColor and 0x00FFFFFF) or 0x33000000
        canvas.drawRoundRect(indicatorRect, 20f.dp(), 20f.dp(), indicatorPaint)

        super.draw(canvas)

        // stroke
        strokePaint.color = if (night) 0x33A5C2FF else 0x22000000
        strokePaint.strokeWidth = 1f.dp()
        val inset = strokePaint.strokeWidth / 2f
        canvas.drawRoundRect(
            rect.left + inset, rect.top + inset,
            rect.right - inset, rect.bottom - inset,
            corner - inset, corner - inset, strokePaint
        )
    }

    private fun updateIndicator(animate: Boolean) {
        if (items.isEmpty() || width == 0) return
        val itemWidth = width.toFloat() / items.size
        val targetX = itemWidth * selectedIndex + itemWidth / 2f
        val indW = itemWidth * 0.5f
        val indH = height * 0.55f
        if (!animate) {
            indicatorX = targetX
            indicatorRect.set(targetX - indW / 2f, (height - indH) / 2f, targetX + indW / 2f, (height + indH) / 2f)
            invalidate()
            return
        }
        indicatorAnim?.cancel()
        indicatorAnim = ValueAnimator.ofFloat(indicatorX, targetX).apply {
            duration = 260
            interpolator = android.view.animation.OvershootInterpolator(1.2f)
            addUpdateListener {
                indicatorX = it.animatedValue as Float
                indicatorRect.set(indicatorX - indW / 2f, (height - indH) / 2f, indicatorX + indW / 2f, (height + indH) / 2f)
                invalidate()
            }
            start()
        }
    }

    private fun Float.dp(): Float = this * resources.displayMetrics.density
    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
}
