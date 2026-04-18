package com.yolomedia.ui.widgets

import android.content.Context
import android.graphics.Matrix
import android.graphics.PointF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView

/**
 * A self-contained zoomable image view. Supports pinch, double-tap zoom,
 * and pan — no third-party PhotoView dependency.
 */
class ZoomableImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private val matrix_ = Matrix()
    private val savedMatrix = Matrix()
    private val start = PointF()
    private val mid = PointF()
    private var mode = MODE_NONE
    private var minScale = 1f
    private var maxScale = 4f
    private var currentScale = 1f

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val newScale = (currentScale * detector.scaleFactor).coerceIn(minScale, maxScale)
            val factor = newScale / currentScale
            currentScale = newScale
            matrix_.postScale(factor, factor, detector.focusX, detector.focusY)
            imageMatrix = matrix_
            return true
        }
    })

    private val doubleTapDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            val target = if (currentScale > 1.1f) 1f else 2.5f
            val factor = target / currentScale
            currentScale = target
            matrix_.postScale(factor, factor, e.x, e.y)
            imageMatrix = matrix_
            return true
        }
    })

    init {
        scaleType = ScaleType.MATRIX
        super.setImageMatrix(matrix_)
    }

    override fun setImageDrawable(drawable: android.graphics.drawable.Drawable?) {
        super.setImageDrawable(drawable)
        post { centerImage() }
    }

    private fun centerImage() {
        val d = drawable ?: return
        if (width == 0 || height == 0) return
        val dw = d.intrinsicWidth.toFloat()
        val dh = d.intrinsicHeight.toFloat()
        val scale = minOf(width / dw, height / dh)
        matrix_.reset()
        matrix_.postScale(scale, scale)
        matrix_.postTranslate((width - dw * scale) / 2f, (height - dh * scale) / 2f)
        currentScale = 1f
        imageMatrix = matrix_
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        doubleTapDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                savedMatrix.set(matrix_)
                start.set(event.x, event.y)
                mode = MODE_DRAG
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                mid.set((event.getX(0) + event.getX(1)) / 2, (event.getY(0) + event.getY(1)) / 2)
                mode = MODE_ZOOM
            }
            MotionEvent.ACTION_MOVE -> {
                if (mode == MODE_DRAG && currentScale > 1.05f) {
                    matrix_.set(savedMatrix)
                    matrix_.postTranslate(event.x - start.x, event.y - start.y)
                    imageMatrix = matrix_
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> mode = MODE_NONE
        }
        parent?.requestDisallowInterceptTouchEvent(currentScale > 1.05f)
        return true
    }

    companion object {
        private const val MODE_NONE = 0
        private const val MODE_DRAG = 1
        private const val MODE_ZOOM = 2
    }
}
