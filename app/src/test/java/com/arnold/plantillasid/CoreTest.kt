package com.arnold.plantillasid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class CoreTest {
    @Test fun rejilla4x3_cubreLienzoConSeparadoresIguales() {
        val rs = LayoutMath.panelRects(2304, 1728, 4, 3)
        assertEquals(12, rs.size)
        val g = LayoutMath.gutter(2304, 1728)
        assertEquals(14, g)
        assertEquals(g, rs[0].l); assertEquals(g, rs[0].t)
        assertEquals(2304 - g, rs[3].r); assertEquals(1728 - g, rs[11].b)
        // paneles iguales (±1 px por redondeo)
        val ws = rs.map { it.w }; val hs = rs.map { it.h }
        assertTrue(ws.max() - ws.min() <= 1); assertTrue(hs.max() - hs.min() <= 1)
        // separador entre columnas
        val sep = rs[1].l - rs[0].r
        assertTrue(sep in g - 1..g + 1)
        // sin solapes
        for (i in rs.indices) for (j in rs.indices) if (i != j) {
            val a = rs[i]; val b = rs[j]
            assertFalse(a.l < b.r && b.l < a.r && a.t < b.b && b.t < a.b)
        }
    }

    @Test fun giro916_tiene6PanelesVerticales() {
        val s = Layouts.GIRO916
        assertEquals(9.0 / 16.0, s.width.toDouble() / s.height, 1e-9)
        val rs = LayoutMath.panelRects(s)
        assertEquals(6, rs.size); assertEquals(s.panels.size, rs.size)
        assertTrue(rs[0].h > rs[0].w)
    }

    @Test fun todosLosFormatosCuadran() {
        for (s in Layouts.TODOS) {
            assertEquals(s.id, s.cols * s.rows, s.panels.size)
            assertTrue(s.id, s.width >= 1080 && s.height >= 1080)
        }
        assertEquals(16.0 / 9.0, Layouts.EDITORIAL169.width.toDouble() / Layouts.EDITORIAL169.height, 1e-9)
        assertEquals(4.0 / 3.0, Layouts.ROSTRO12.width.toDouble() / Layouts.ROSTRO12.height, 1e-9)
    }

    @Test fun escalaDeVistaPrevia() {
        val rs = LayoutMath.panelRects(Layouts.ROSTRO12, 0.25)
        assertEquals(12, rs.size)
        assertTrue(rs.last().r <= 576)
    }

    @Test fun recorteCubrir_mantieneProporcionYLimites() {
        val c = LayoutMath.coverCrop(4000, 3000, 500, 500, 1.0, 0.0, 0.0)
        assertEquals(1.0, c.w / c.h, 1e-6)
        assertEquals(3000.0, c.h, 1e-6)
        assertEquals(500.0, c.l, 1e-6)
        val z = LayoutMath.coverCrop(4000, 3000, 500, 500, 2.0, 1.0, -1.0)
        assertEquals(1500.0, z.w, 1e-6)
        assertEquals(4000.0, z.r, 1e-6)
        assertEquals(0.0, z.t, 1e-6)
        val fuera = LayoutMath.coverCrop(1000, 1000, 300, 600, 1.0, 5.0, 5.0)
        assertTrue(fuera.l >= 0 && fuera.r <= 1000.0001 && fuera.t >= 0 && fuera.b <= 1000.0001)
        assertEquals(0.5, fuera.w / fuera.h, 1e-6)
    }

    @Test fun arrastreMueveEnSentidoContrario() {
        val (dx, dy) = LayoutMath.panDelta(4000, 3000, 500, 500, 1.0, 100.0, 0.0)
        assertTrue(dx < 0); assertEquals(0.0, dy, 1e-9)
    }

    @Test fun toqueEncuentraPanel() {
        val rs = LayoutMath.panelRects(2304, 1728, 4, 3)
        assertEquals(0, LayoutMath.hit(rs, 20.0, 20.0))
        assertEquals(11, LayoutMath.hit(rs, 2300.0 - 20, 1720.0 - 20))
        assertEquals(-1, LayoutMath.hit(rs, 2.0, 2.0))
    }

    @Test fun nitidez_planaEsCeroYBordesSuben() {
        val w = 32; val h = 32
        val plana = IntArray(w * h) { 128 }
        assertEquals(0.0, Sharpness.laplacianVariance(plana, w, h), 1e-9)
        val tablero = IntArray(w * h) { i -> if (((i % w) / 2 + (i / w) / 2) % 2 == 0) 0 else 255 }
        val borroso = IntArray(w * h) { i -> 100 + ((i % w) * 2) }
        val vt = Sharpness.laplacianVariance(tablero, w, h)
        val vb = Sharpness.laplacianVariance(borroso, w, h)
        assertTrue(vt > 1000); assertTrue(vb < 1.0); assertTrue(vt > vb)
        assertEquals("Nítida", Sharpness.etiqueta(vt)); assertEquals("Borrosa", Sharpness.etiqueta(vb))
    }

    @Test fun nitidez_gris() {
        val g = Sharpness.toGray(intArrayOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFFFF0000.toInt()))
        assertEquals(255, g[0]); assertEquals(0, g[1]); assertEquals(76, g[2])
    }

    @Test fun nitidez_mejores() {
        assertEquals(setOf(1, 3), Sharpness.mejores(listOf(1.0, 9.0, 2.0, 8.0), 2))
    }

    @Test fun tiemposDeFotogramas() {
        assertEquals(listOf(500L, 1500L, 2500L), Frames.tiempos(3000, 1000, 60))
        val muchos = Frames.tiempos(600_000, 500, 40)
        assertEquals(40, muchos.size)
        assertTrue(muchos.last() < 600_000)
        assertTrue(Frames.tiempos(0, 1000, 10).isEmpty())
    }

    @Test fun autollenado_respetaAngulosYReparte() {
        val refs = listOf(
            RefInfo("a", Angulos.CARA_FRENTE, 100.0), RefInfo("b", Angulos.CARA_FRENTE, 300.0),
            RefInfo("c", Angulos.ESPALDA, 50.0), RefInfo("d", Angulos.CUERPO_FRENTE, 80.0)
        )
        val r = AutoFill.asignar(Layouts.GIRO916.panels, refs)
        assertEquals("d", r[0]); assertEquals("c", r[3])
        val f = AutoFill.asignar(Layouts.ROSTRO12.panels, refs)
        assertEquals("b", f[0])
        assertTrue(f.all { it == "a" || it == "b" })
        assertTrue(AutoFill.asignar(Layouts.ROSTRO12.panels, emptyList()).all { it == null })
    }

    @Test fun checklistDeReferencias() {
        val ok = Angulos.checklist(listOf(Angulos.CARA_FRENTE, Angulos.CARA_34_IZQ, Angulos.CUERPO_FRENTE, Angulos.CUERPO_PERFIL, Angulos.ESPALDA))
        assertTrue(ok.all { it.ok })
        assertFalse(Angulos.checklist(emptyList()).any { it.ok })
    }

    @Test fun columnasHojaContacto() {
        assertEquals(1, LayoutMath.contactCols(1)); assertEquals(3, LayoutMath.contactCols(6)); assertEquals(6, LayoutMath.contactCols(50))
    }

    @Test fun tiemposRango_basicoYLimites() {
        // Rango exacto dentro de un video de 5 minutos (300_000 ms)
        val r = Frames.tiemposRango(30_000L, 40_000L, 300_000L, 2_000L, 60)
        assertEquals(listOf(31_000L, 33_000L, 35_000L, 37_000L, 39_000L), r)
        assertTrue(r.all { it in 30_000L..40_000L })

        // start >= end devuelve vacio
        assertTrue(Frames.tiemposRango(50_000L, 50_000L, 100_000L, 1_000L, 60).isEmpty())
        assertTrue(Frames.tiemposRango(60_000L, 20_000L, 100_000L, 1_000L, 60).isEmpty())

        // dur == 0 devuelve vacio
        assertTrue(Frames.tiemposRango(0L, 10_000L, 0L, 1_000L, 60).isEmpty())

        // end > dur se recorta a dur
        val clamped = Frames.tiemposRango(8_000L, 999_000L, 10_000L, 1_000L, 60)
        assertEquals(listOf(8_500L, 9_500L), clamped)
        assertTrue(clamped.all { it in 8_000L..10_000L })

        // Rango muy corto menor que intervaloMs devuelve al menos 1 fotograma en el centro
        val corto = Frames.tiemposRango(10_000L, 10_400L, 60_000L, 5_000L, 60)
        assertEquals(listOf(10_200L), corto)

        // Supera maxFrames: reparte parejo dentro de [start, end]
        val cap = Frames.tiemposRango(60_000L, 180_000L, 300_000L, 500L, 30)
        assertEquals(30, cap.size)
        assertTrue(cap.first() >= 60_000L)
        assertTrue(cap.last() <= 180_000L)
    }

    @Test fun parseMinSec_validoEInvalido() {
        assertEquals(0L, Frames.parseMinSec("0", "0"))
        assertEquals(30_000L, Frames.parseMinSec("00", "30"))
        assertEquals(135_000L, Frames.parseMinSec("2", "15"))
        assertEquals(120_000L, Frames.parseMinSec("2", ""))
        assertEquals(45_000L, Frames.parseMinSec("", "45"))
        assertNull(Frames.parseMinSec("", ""))
        assertNull(Frames.parseMinSec("1", "60"))
        assertNull(Frames.parseMinSec("1", "99"))
        assertNull(Frames.parseMinSec("-1", "10"))
        assertNull(Frames.parseMinSec("abc", "10"))
    }

    @Test fun formatMinSecYDuracion() {
        assertEquals("00:00", Frames.formatMinSec(0L))
        assertEquals("00:30", Frames.formatMinSec(30_000L))
        assertEquals("02:15", Frames.formatMinSec(135_000L))
        assertEquals("1:05:09", Frames.formatMinSec(3_909_000L))
        assertEquals("30 s", Frames.formatDuracion(30_000L))
        assertEquals("2 min", Frames.formatDuracion(120_000L))
        assertEquals("1 min 45 s", Frames.formatDuracion(105_000L))
        assertEquals("1 h 05 min 09 s", Frames.formatDuracion(3_909_000L))
    }
}
