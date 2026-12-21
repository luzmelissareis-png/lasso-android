package com.example.lasso

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConcaveHullTest {
    private fun grid(n: Int, step: Double) =
        (0..n).flatMap { i -> (0..n).map { j -> Pt(i * step, j * step) } }

    @Test fun poucosPontosFechaOAnel() {
        val h = ConcaveHull.hull(listOf(Pt(0.0, 0.0), Pt(1.0, 0.0), Pt(0.0, 1.0)))
        assertEquals(h.first(), h.last())
        assertEquals(4, h.size)
    }

    @Test fun grade_comConcavidadeGrande_viraOFechoConvexo() {
        val h = ConcaveHull.hull(grid(10, 10.0), concavity = 10_000.0)
        assertEquals(h.first(), h.last())
        assertEquals(5, h.size) // 4 cantos + fechamento
    }

    @Test fun contornoSoTemPontosDaEntradaEEFechado() {
        val u = (0..10).map { Pt(0.0, it * 10.0) } +
                (0..10).map { Pt(it * 10.0, 0.0) } +
                (0..10).map { Pt(100.0, it * 10.0) }
        val h = ConcaveHull.hull(u, concavity = 25.0)
        assertEquals(h.first(), h.last())
        assertTrue(h.all { it in u })
        assertTrue(h.size >= 5)
    }

    @Test fun pontosAlinhadosNaoQuebram() {
        val h = ConcaveHull.hull((0..9).map { Pt(it.toDouble(), 0.0) })
        assertTrue(h.isNotEmpty())
    }
}
