package com.arnold.plantillasid

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.min
import kotlin.math.roundToInt

/** Editor de un panel: pellizca para zoom y arrastra para mover el encuadre. */
class PanelEditView(ctx: Context, private val aspect: Double, val state: PanelState, private val onChange: () -> Unit) : View(ctx) {
    var bitmap: Bitmap? = null
        set(v) { field = v; invalidate() }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val guide = Paint().apply { color = Color.argb(70, 0, 0, 0); strokeWidth = 2f }
    private val empty = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.GRAY; textAlign = Paint.Align.CENTER; textSize = 40f }
    private var lastX = 0f
    private var lastY = 0f
    private val scaler = ScaleGestureDetector(ctx, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            state.zoom = (state.zoom * d.scaleFactor).coerceIn(1.0, 8.0)
            invalidate(); onChange(); return true
        }
    })

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        val maxW = MeasureSpec.getSize(wSpec)
        val maxH = (resources.displayMetrics.heightPixels * 0.45).roundToInt()
        var w = maxW
        var h = (w / aspect).roundToInt()
        if (h > maxH) { h = maxH; w = (h * aspect).roundToInt() }
        setMeasuredDimension(w, h)
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.WHITE)
        val b = bitmap
        if (b == null) {
            c.drawText("Elige una imagen abajo", width / 2f, height / 2f, empty)
            return
        }
        val cr = LayoutMath.coverCrop(b.width, b.height, width, height, state.zoom, state.panX, state.panY)
        c.drawBitmap(b, Rect(cr.l.roundToInt(), cr.t.roundToInt(), cr.r.roundToInt(), cr.b.roundToInt()), Rect(0, 0, width, height), paint)
        for (i in 1..2) {
            c.drawLine(width * i / 3f, 0f, width * i / 3f, height.toFloat(), guide)
            c.drawLine(0f, height * i / 3f, width.toFloat(), height * i / 3f, guide)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        scaler.onTouchEvent(e)
        val b = bitmap ?: return true
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { lastX = e.x; lastY = e.y }
            MotionEvent.ACTION_POINTER_UP -> { lastX = e.x; lastY = e.y }
            MotionEvent.ACTION_MOVE -> if (!scaler.isInProgress && e.pointerCount == 1) {
                val (dx, dy) = LayoutMath.panDelta(b.width, b.height, width, height, state.zoom, (e.x - lastX).toDouble(), (e.y - lastY).toDouble())
                state.panX = (state.panX + dx).coerceIn(-1.0, 1.0)
                state.panY = (state.panY + dy).coerceIn(-1.0, 1.0)
                lastX = e.x; lastY = e.y
                invalidate(); onChange()
            } else { lastX = e.x; lastY = e.y }
        }
        return true
    }

    @Suppress("unused") private fun unused() = min(1, 2)
}
