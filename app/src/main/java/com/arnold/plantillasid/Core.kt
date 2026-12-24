package com.arnold.plantillasid

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Lógica pura (sin Android) para que se pueda probar con pruebas unitarias. */

data class RectI(val l: Int, val t: Int, val r: Int, val b: Int) {
    val w: Int get() = r - l
    val h: Int get() = b - t
}

data class RectD(val l: Double, val t: Double, val r: Double, val b: Double) {
    val w: Double get() = r - l
    val h: Double get() = b - t
}

data class PanelSpec(val n: Int, val label: String, val want: String)

data class LayoutSpec(
    val id: String,
    val name: String,
    val ratio: String,
    val desc: String,
    val width: Int,
    val height: Int,
    val cols: Int,
    val rows: Int,
    val panels: List<PanelSpec>,
    val promptId: String,
    val gutterColor: Int = 0xFFFFFFFF.toInt()
)

object Angulos {
    const val SIN = "Sin etiqueta"
    const val CARA_FRENTE = "Cara frente"
    const val CARA_34_IZQ = "Cara ¾ izquierda"
    const val CARA_34_DER = "Cara ¾ derecha"
    const val PERFIL_IZQ = "Perfil izquierdo"
    const val PERFIL_DER = "Perfil derecho"
    const val CARA_SONRISA = "Cara sonriendo"
    const val CUERPO_FRENTE = "Cuerpo completo frente"
    const val CUERPO_34 = "Cuerpo completo ¾"
    const val CUERPO_PERFIL = "Cuerpo completo perfil"
    const val ESPALDA = "Espalda"
    const val ROPA = "Detalle de ropa"

    val CARA = listOf(CARA_FRENTE, CARA_34_IZQ, CARA_34_DER, PERFIL_IZQ, PERFIL_DER, CARA_SONRISA)
    val CUERPO = listOf(CUERPO_FRENTE, CUERPO_34, CUERPO_PERFIL, ESPALDA, ROPA)
    val TODOS = CARA + CUERPO + listOf(SIN)

    fun grupo(tag: String): String = when (tag) {
        in CARA -> "cara"
        in CUERPO -> "cuerpo"
        else -> "otro"
    }

    data class Item(val texto: String, val ok: Boolean)

    /** Regla de los documentos: 4–6 fotogramas nítidos: 2 de cara, 2 de cuerpo completo, 1 de perfil y 1 de espalda. */
    fun checklist(tags: List<String>): List<Item> {
        val cara = tags.count { it == CARA_FRENTE || it == CARA_34_IZQ || it == CARA_34_DER || it == CARA_SONRISA }
        val cuerpo = tags.count { it == CUERPO_FRENTE || it == CUERPO_34 || it == CUERPO_PERFIL }
        val perfil = tags.count { it == PERFIL_IZQ || it == PERFIL_DER || it == CUERPO_PERFIL }
        val espalda = tags.count { it == ESPALDA }
        return listOf(
            Item("2 de cara (tienes $cara)", cara >= 2),
            Item("2 de cuerpo completo (tienes $cuerpo)", cuerpo >= 2),
            Item("1 de perfil (tienes $perfil)", perfil >= 1),
            Item("1 de espalda, si existe (tienes $espalda)", espalda >= 1),
            Item("Total: ideal 4–6 nítidas (tienes ${tags.size})", tags.size in 4..6)
        )
    }
}

object Layouts {
    private const val W = 0xFFFFFFFF.toInt()
    private const val GRIS = 0xFFE0E0E0.toInt()
    private fun p(vararg x: Pair<String, String>) = x.mapIndexed { i, (l, w) -> PanelSpec(i + 1, l, w) }
    private val A = Angulos

    val ROSTRO12 = LayoutSpec(
        "rostro12", "Hoja de rostro 12 paneles", "4:3",
        "V1 · Grilla 4×3, cabeza y hombros. La primera que debes hacer.",
        2304, 1728, 4, 3,
        p("Frente neutral" to A.CARA_FRENTE, "Frente sonrisa suave" to A.CARA_SONRISA,
            "¾ hacia la izquierda" to A.CARA_34_IZQ, "¾ hacia la derecha" to A.CARA_34_DER,
            "Perfil izquierdo" to A.PERFIL_IZQ, "Perfil derecho" to A.PERFIL_DER,
            "Mentón arriba" to A.CARA_FRENTE, "Mentón abajo" to A.CARA_FRENTE,
            "Cabeza inclinada" to A.CARA_FRENTE, "¾ izquierda sonriendo" to A.CARA_34_IZQ,
            "¾ derecha sonriendo" to A.CARA_34_DER, "Sonrisa abierta" to A.CARA_SONRISA),
        "face"
    )
    val GIRO916 = LayoutSpec(
        "giro916", "Giro de cuerpo completo", "9:16",
        "2 columnas × 3 filas, cuerpo completo de cabeza a pies.",
        2160, 3840, 2, 3,
        p("Frente" to A.CUERPO_FRENTE, "¾ hacia la izquierda" to A.CUERPO_34,
            "Perfil izquierdo" to A.CUERPO_PERFIL, "Espalda" to A.ESPALDA,
            "¾ hacia la derecha" to A.CUERPO_34, "Perfil derecho" to A.CUERPO_PERFIL),
        "body"
    )
    val EDITORIAL169 = LayoutSpec(
        "editorial169", "Hoja editorial combinada", "16:9",
        "3 bandas: cuerpo completo, medio cuerpo y primeros planos + detalle de ropa.",
        3840, 2160, 4, 3,
        p("Cuerpo frente" to A.CUERPO_FRENTE, "Cuerpo ¾ izquierda" to A.CUERPO_34,
            "Cuerpo perfil" to A.CUERPO_PERFIL, "Cuerpo espalda" to A.ESPALDA,
            "Medio cuerpo ¾ derecha" to A.CUERPO_34, "Caminando hacia cámara" to A.CUERPO_FRENTE,
            "Brazos cruzados" to A.CUERPO_FRENTE, "Mirando sobre el hombro" to A.ESPALDA,
            "Cara frente neutral" to A.CARA_FRENTE, "Cara sonriendo" to A.CARA_SONRISA,
            "Cara ¾" to A.CARA_34_IZQ, "Detalle de la ropa" to A.ROPA),
        "edit"
    )
    val EXPRESIONES12 = LayoutSpec(
        "expresiones12", "Hoja de 12 expresiones", "4:3",
        "V5 · Misma cara de frente con 12 expresiones naturales.",
        2304, 1728, 4, 3,
        p("Neutral" to A.CARA_FRENTE, "Sonrisa suave" to A.CARA_SONRISA,
            "Sonrisa con dientes" to A.CARA_SONRISA, "Riendo" to A.CARA_SONRISA,
            "Sorpresa" to A.CARA_FRENTE, "Pensativo" to A.CARA_FRENTE,
            "Serio" to A.CARA_FRENTE, "Triste" to A.CARA_FRENTE,
            "Curioso" to A.CARA_FRENTE, "Seguro" to A.CARA_FRENTE,
            "Relajado, ojos cerrados" to A.CARA_FRENTE, "Hablando" to A.CARA_FRENTE),
        "expr"
    )
    val CUERPO12 = LayoutSpec(
        "cuerpo12", "Hoja de cuerpo 12 paneles (V02)", "4:3",
        "V2 · 8 ángulos de giro y 4 poses, cuerpo completo.",
        2304, 1728, 4, 3,
        p("Frente" to A.CUERPO_FRENTE, "¾ izquierda" to A.CUERPO_34,
            "Perfil izquierdo" to A.CUERPO_PERFIL, "¾ espalda izquierda" to A.ESPALDA,
            "Espalda" to A.ESPALDA, "¾ espalda derecha" to A.ESPALDA,
            "Perfil derecho" to A.CUERPO_PERFIL, "¾ derecha" to A.CUERPO_34,
            "Postura relajada" to A.CUERPO_FRENTE, "Brazos cruzados" to A.CUERPO_FRENTE,
            "Caminando hacia cámara" to A.CUERPO_FRENTE, "Mirando hacia atrás" to A.ESPALDA),
        "v02"
    )
    val COMBINADA12 = LayoutSpec(
        "combinada12", "Hoja combinada 12 paneles (V03)", "4:3",
        "V3 · 8 de cuerpo completo arriba y 4 primeros planos abajo.",
        2304, 1728, 4, 3,
        p("Frente" to A.CUERPO_FRENTE, "¾ izquierda" to A.CUERPO_34,
            "Perfil izquierdo" to A.CUERPO_PERFIL, "Espalda" to A.ESPALDA,
            "Perfil derecho" to A.CUERPO_PERFIL, "¾ derecha" to A.CUERPO_34,
            "Postura relajada" to A.CUERPO_FRENTE, "Caminando" to A.CUERPO_FRENTE,
            "Primer plano frente" to A.CARA_FRENTE, "Primer plano ¾ izquierda" to A.CARA_34_IZQ,
            "Primer plano ¾ derecha" to A.CARA_34_DER, "Primer plano sonrisa" to A.CARA_SONRISA),
        "v03"
    )
    val CABEZA916 = LayoutSpec(
        "cabeza916", "Giro de cabeza", "9:16",
        "6 paneles verticales de cabeza y hombros, separadores gris claro.",
        2160, 3840, 2, 3,
        p("Frente" to A.CARA_FRENTE, "¾ izquierda" to A.CARA_34_IZQ,
            "Perfil izquierdo" to A.PERFIL_IZQ, "Parte de atrás de la cabeza" to A.ESPALDA,
            "¾ derecha" to A.CARA_34_DER, "Perfil derecho" to A.PERFIL_DER),
        "head", GRIS
    )
    val GIRO360 = LayoutSpec(
        "giro360", "Giro 360° (8 ángulos)", "4:3",
        "V4 · 4×2, cuerpo completo cada 45°, misma pose y escala.",
        2304, 1728, 4, 2,
        p("0° frente" to A.CUERPO_FRENTE, "45°" to A.CUERPO_34,
            "90° perfil izquierdo" to A.CUERPO_PERFIL, "135°" to A.ESPALDA,
            "180° espalda" to A.ESPALDA, "225°" to A.ESPALDA,
            "270° perfil derecho" to A.CUERPO_PERFIL, "315°" to A.CUERPO_34),
        "master"
    )

    val TODOS = listOf(ROSTRO12, GIRO916, EXPRESIONES12, CUERPO12, COMBINADA12, GIRO360, CABEZA916, EDITORIAL169)
    fun byId(id: String): LayoutSpec = TODOS.firstOrNull { it.id == id } ?: ROSTRO12
}

object LayoutMath {
    /** Separador fino: 0,8 % del lado menor (mínimo 4 px). */
    fun gutter(w: Int, h: Int): Int = max(4, (min(w, h) * 0.008).roundToInt())

    fun panelRects(w: Int, h: Int, cols: Int, rows: Int, g: Int = gutter(w, h)): List<RectI> {
        val cw = (w - g * (cols + 1)).toDouble() / cols
        val ch = (h - g * (rows + 1)).toDouble() / rows
        val out = ArrayList<RectI>(cols * rows)
        for (r in 0 until rows) for (c in 0 until cols) {
            val l = (g + c * (cw + g)).roundToInt()
            val t = (g + r * (ch + g)).roundToInt()
            val rr = (g + c * (cw + g) + cw).roundToInt()
            val bb = (g + r * (ch + g) + ch).roundToInt()
            out.add(RectI(l, t, rr, bb))
        }
        return out
    }

    fun panelRects(spec: LayoutSpec, scale: Double = 1.0): List<RectI> {
        val w = (spec.width * scale).roundToInt()
        val h = (spec.height * scale).roundToInt()
        return panelRects(w, h, spec.cols, spec.rows)
    }

    /** Recorte tipo "cubrir": la imagen llena el panel; zoom ≥ 1 y desplazamiento pan en [-1, 1]. */
    fun coverCrop(imgW: Int, imgH: Int, dstW: Int, dstH: Int, zoom: Double, panX: Double, panY: Double): RectD {
        val z = zoom.coerceIn(1.0, 8.0)
        val s = max(dstW.toDouble() / imgW, dstH.toDouble() / imgH) * z
        val vw = min(imgW.toDouble(), dstW / s)
        val vh = min(imgH.toDouble(), dstH / s)
        val px = panX.coerceIn(-1.0, 1.0)
        val py = panY.coerceIn(-1.0, 1.0)
        val cx = imgW / 2.0 + px * (imgW - vw) / 2.0
        val cy = imgH / 2.0 + py * (imgH - vh) / 2.0
        return RectD(cx - vw / 2, cy - vh / 2, cx + vw / 2, cy + vh / 2)
    }

    /** Convierte un arrastre del dedo (en píxeles del panel) en cambio de pan. */
    fun panDelta(imgW: Int, imgH: Int, dstW: Int, dstH: Int, zoom: Double, dx: Double, dy: Double): Pair<Double, Double> {
        val z = zoom.coerceIn(1.0, 8.0)
        val s = max(dstW.toDouble() / imgW, dstH.toDouble() / imgH) * z
        val slackX = imgW - dstW / s
        val slackY = imgH - dstH / s
        val ddx = if (slackX > 0.5) -2.0 * (dx / s) / slackX else 0.0
        val ddy = if (slackY > 0.5) -2.0 * (dy / s) / slackY else 0.0
        return ddx to ddy
    }

    /** Índice del panel que contiene el punto, o -1. */
    fun hit(rects: List<RectI>, x: Double, y: Double): Int =
        rects.indexOfFirst { x >= it.l && x < it.r && y >= it.t && y < it.b }

    /** Columnas para la hoja de contacto de n imágenes. */
    fun contactCols(n: Int): Int = if (n <= 1) 1 else min(6, ceil(sqrt(n.toDouble())).toInt())
}

object Sharpness {
    fun toGray(argb: IntArray): IntArray = IntArray(argb.size) {
        val c = argb[it]
        val r = (c shr 16) and 0xFF
        val g = (c shr 8) and 0xFF
        val b = c and 0xFF
        (r * 299 + g * 587 + b * 114) / 1000
    }

    /** Varianza del Laplaciano (kernel 4-vecinos). Más alto = más nítido. */
    fun laplacianVariance(gray: IntArray, w: Int, h: Int): Double {
        if (w < 3 || h < 3) return 0.0
        var sum = 0.0
        var sumSq = 0.0
        var n = 0
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x
                val v = (gray[i - 1] + gray[i + 1] + gray[i - w] + gray[i + w] - 4 * gray[i]).toDouble()
                sum += v
                sumSq += v * v
                n++
            }
        }
        val mean = sum / n
        return sumSq / n - mean * mean
    }

    fun etiqueta(score: Double): String = when {
        score >= 150 -> "Nítida"
        score >= 60 -> "Aceptable"
        else -> "Borrosa"
    }

    /** Índices de las n más nítidas. */
    fun mejores(scores: List<Double>, n: Int): Set<Int> =
        scores.withIndex().sortedByDescending { it.value }.take(n).map { it.index }.toSet()
}

object Frames {
    /** Tiempos (ms) para sacar un fotograma cada intervaloMs dentro de [startMs, endMs]; si superan maxFrames, se reparten parejo. */
    fun tiemposRango(startMs: Long, endMs: Long, durMs: Long, intervaloMs: Long, maxFrames: Int): List<Long> {
        if (durMs <= 0 || intervaloMs <= 0 || maxFrames <= 0) return emptyList()
        val s = startMs.coerceIn(0L, durMs)
        val e = endMs.coerceIn(0L, durMs)
        if (e <= s) return emptyList()
        val span = e - s
        val out = ArrayList<Long>()
        var t = s + min(intervaloMs / 2, span / 2)
        while (t < e) { out.add(t); t += intervaloMs }
        if (out.isEmpty()) out.add(s + span / 2)
        if (out.size <= maxFrames) return out
        val paso = span.toDouble() / maxFrames
        return (0 until maxFrames).map { (s + paso / 2 + it * paso).toLong().coerceIn(s, e) }
    }

    /** Tiempos (ms) para todo el video (compatibilidad). */
    fun tiempos(durMs: Long, intervaloMs: Long, maxFrames: Int): List<Long> =
        tiemposRango(0L, durMs, durMs, intervaloMs, maxFrames)

    /** Parsea minutos y segundos a milisegundos. Segundos deben estar en 0..59. */
    fun parseMinSec(minStr: String, secStr: String): Long? {
        val mTxt = minStr.trim()
        val sTxt = secStr.trim()
        if (mTxt.isEmpty() && sTxt.isEmpty()) return null
        val m = if (mTxt.isEmpty()) 0L else mTxt.toLongOrNull() ?: return null
        val s = if (sTxt.isEmpty()) 0L else sTxt.toLongOrNull() ?: return null
        if (m < 0L || s < 0L || s >= 60L) return null
        return (m * 60L + s) * 1000L
    }

    private fun pad2(n: Long): String = if (n < 10L) "0$n" else "$n"

    /** Formatea ms como mm:ss, o h:mm:ss si >= 1 hora. */
    fun formatMinSec(ms: Long): String {
        val totalSec = max(0L, ms / 1000L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0L) "$h:${pad2(m)}:${pad2(s)}" else "${pad2(m)}:${pad2(s)}"
    }

    /** Formatea una duración corta en español legible (ej.: "1 min 45 s", "30 s"). */
    fun formatDuracion(ms: Long): String {
        val totalSec = max(0L, ms / 1000L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return when {
            h > 0L -> "$h h ${pad2(m)} min ${pad2(s)} s"
            m > 0L && s > 0L -> "$m min $s s"
            m > 0L -> "$m min"
            else -> "$s s"
        }
    }
}

data class RefInfo(val id: String, val tag: String, val score: Double)

object AutoFill {
    /** Asigna una referencia a cada panel según el ángulo pedido; reparte para no repetir y prefiere la más nítida. */
    fun asignar(panels: List<PanelSpec>, refs: List<RefInfo>): List<String?> {
        if (refs.isEmpty()) return panels.map { null }
        val uso = HashMap<String, Int>()
        return panels.map { p ->
            val exactos = refs.filter { it.tag == p.want }
            val grupo = refs.filter { Angulos.grupo(it.tag) == Angulos.grupo(p.want) }
            val cands = when {
                exactos.isNotEmpty() -> exactos
                grupo.isNotEmpty() -> grupo
                else -> refs
            }
            val elegido = cands.sortedWith(compareBy<RefInfo> { uso[it.id] ?: 0 }.thenByDescending { it.score }).first()
            uso[elegido.id] = (uso[elegido.id] ?: 0) + 1
            elegido.id
        }
    }
}
