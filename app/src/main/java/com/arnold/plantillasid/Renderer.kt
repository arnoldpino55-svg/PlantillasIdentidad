package com.arnold.plantillasid

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Renderer {
    /**
     * Dibuja la plantilla. scale = 1 es la resolución final.
     * preview = true dibuja el número y el nombre del panel vacío como guía (nunca en la exportación).
     */
    fun render(ctx: Context, spec: LayoutSpec, states: List<PanelState>, persona: Persona?, labels: Boolean, scale: Double, preview: Boolean): Bitmap {
        val w = (spec.width * scale).roundToInt()
        val h = (spec.height * scale).roundToInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(spec.gutterColor)
        val rects = LayoutMath.panelRects(w, h, spec.cols, spec.rows)
        val white = Paint().apply { color = Color.WHITE }
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        rects.forEachIndexed { i, r ->
            c.drawRect(r.l.toFloat(), r.t.toFloat(), r.r.toFloat(), r.b.toFloat(), white)
            val st = states.getOrNull(i)
            val ref = persona?.refs?.firstOrNull { it.id == st?.refId }
            var drawn = false
            if (st != null && ref != null) {
                val file = Store.refFile(ctx, ref)
                val need = (max(r.w, r.h) * st.zoom.coerceIn(1.0, 8.0) * 1.2).roundToInt()
                val src = if (preview) Img.thumb(file, min(1024, max(256, need))) else Img.decodeFile(file, max(need, 1024))
                if (src != null) {
                    val cr = LayoutMath.coverCrop(src.width, src.height, r.w, r.h, st.zoom, st.panX, st.panY)
                    c.drawBitmap(src, Rect(cr.l.roundToInt(), cr.t.roundToInt(), cr.r.roundToInt(), cr.b.roundToInt()),
                        Rect(r.l, r.t, r.r, r.b), p)
                    if (!preview && src.isMutable.not()) { /* el GC la libera */ }
                    drawn = true
                }
            }
            val spc = spec.panels[i]
            if (labels) drawLabel(c, r, "${spc.n}. ${spc.label}")
            else if (preview && !drawn) drawHint(c, r, "${spc.n}", spc.label)
        }
        return bmp
    }

    private fun drawLabel(c: Canvas, r: RectI, text: String) {
        val ts = max(10f, r.h * 0.045f)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = ts; typeface = Typeface.DEFAULT_BOLD }
        val pad = ts * 0.35f
        var t = text
        while (tp.measureText(t) > r.w - pad * 4 && t.length > 4) t = t.dropLast(2) + "…"
        val tw = tp.measureText(t)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(225, 255, 255, 255) }
        val x = r.l + pad
        val y = r.b - pad
        c.drawRoundRect(RectF(x, y - ts - pad, x + tw + pad * 2, y), pad, pad, bg)
        c.drawText(t, x + pad, y - pad * 0.9f, tp)
    }

    private fun drawHint(c: Canvas, r: RectI, n: String, label: String) {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(170, 170, 170); textAlign = Paint.Align.CENTER }
        tp.textSize = max(10f, r.h * 0.22f)
        c.drawText(n, r.l + r.w / 2f, r.t + r.h * 0.48f, tp)
        tp.textSize = max(8f, min(r.h * 0.07f, r.w * 0.075f))
        var t = label
        while (tp.measureText(t) > r.w * 0.92f && t.length > 4) t = t.dropLast(2) + "…"
        c.drawText(t, r.l + r.w / 2f, r.t + r.h * 0.68f, tp)
    }

    /** Hoja de contacto: todas las referencias completas (sin recortar) sobre blanco. */
    fun contactSheet(ctx: Context, persona: Persona, labels: Boolean, cell: Int = 900): Bitmap? {
        val refs = persona.refs.filter { Store.refFile(ctx, it).exists() }
        if (refs.isEmpty()) return null
        val cols = LayoutMath.contactCols(refs.size)
        val rows = (refs.size + cols - 1) / cols
        val g = 16
        val w = cols * cell + (cols + 1) * g
        val h = rows * cell + (rows + 1) * g
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        refs.forEachIndexed { i, ref ->
            val col = i % cols; val row = i / cols
            val l = g + col * (cell + g); val t = g + row * (cell + g)
            val b = Img.decodeFile(Store.refFile(ctx, ref), cell * 2) ?: return@forEachIndexed
            val s = min(cell.toFloat() / b.width, cell.toFloat() / b.height)
            val dw = b.width * s; val dh = b.height * s
            val dl = l + (cell - dw) / 2f; val dt = t + (cell - dh) / 2f
            c.drawBitmap(b, null, RectF(dl, dt, dl + dw, dt + dh), p)
            if (labels) drawLabel(c, RectI(l, t, l + cell, t + cell), "${i + 1}. ${ref.tag}")
        }
        return bmp
    }
}
