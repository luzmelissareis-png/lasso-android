package com.example.lasso

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

data class Pt(val x: Double, val y: Double)

/**
 * Contorno côncavo (fecho convexo refinado). Port em Kotlin do algoritmo do hull.js
 * (Andrii Heonia, licença MIT), escrito de memória e conferido contra o que o
 * disassembly mostrou: distância² contra concavity², cosseno nos dois vértices,
 * teste de cruzamento e caixa de busca que cresce sobre uma grade.
 *
 * [concavity] é o comprimento máximo de aresta, na unidade das coordenadas (pixels).
 * Retorna um anel fechado (o primeiro ponto se repete no fim).
 */
object ConcaveHull {
    private val MAX_ANGLE_COS = cos(90.0 * PI / 180.0)
    private const val MAX_SEARCH_PCT = 0.6

    fun hull(input: List<Pt>, concavity: Double = 20.0): List<Pt> {
        val points = input.distinct().sortedWith(compareBy({ it.x }, { it.y }))
        if (points.size < 4) return if (points.isEmpty()) points else points + points[0]

        val w = points.maxOf { it.x } - points.minOf { it.x }
        val h = points.maxOf { it.y } - points.minOf { it.y }
        val convex = convexHull(points).toMutableList()
        if (w <= 0.0 || h <= 0.0) return convex

        val maxSearch = max(w, h) * MAX_SEARCH_PCT
        val cellSize = max(1.0, ceil(1.0 / (points.size / (w * h)).pow(0.5)))
        val onHull = convex.toHashSet()
        val grid = Grid(points.filter { it !in onHull }, cellSize)
        concave(convex, concavity * concavity, maxSearch, grid)
        return convex
    }

    private fun concave(convex: MutableList<Pt>, maxSq: Double, maxSearch: Double, grid: Grid) {
        val skip = HashSet<String>()
        var inserted: Boolean
        do {
            inserted = false
            var i = 0
            while (i < convex.size - 1) {
                val a = convex[i]
                val b = convex[i + 1]
                val key = "${a.x},${a.y},${b.x},${b.y}"
                if (sqLen(a, b) < maxSq || key in skip) { i++; continue }

                var box = doubleArrayOf(min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y))
                var scale = 0
                var mid: Pt?
                var bw: Double
                var bh: Double
                do {
                    box = grid.extend(box, scale)
                    bw = box[2] - box[0]
                    bh = box[3] - box[1]
                    mid = midPoint(a, b, grid.range(box), convex)
                    scale++
                } while (mid == null && (maxSearch > bw || maxSearch > bh))

                if (bw >= maxSearch && bh >= maxSearch) skip.add(key)
                if (mid != null) {
                    convex.add(i + 1, mid)
                    grid.remove(mid)
                    inserted = true
                }
                i++
            }
        } while (inserted)
    }

    private fun midPoint(a: Pt, b: Pt, candidates: List<Pt>, ring: List<Pt>): Pt? {
        var best: Pt? = null
        var c1 = MAX_ANGLE_COS
        var c2 = MAX_ANGLE_COS
        for (p in candidates) {
            val k1 = cosAngle(a, b, p)
            val k2 = cosAngle(b, a, p)
            if (k1 > c1 && k2 > c2 && !intersect(a, p, ring) && !intersect(b, p, ring)) {
                c1 = k1; c2 = k2; best = p
            }
        }
        return best
    }

    private fun sqLen(a: Pt, b: Pt) = (a.x - b.x).pow(2) + (a.y - b.y).pow(2)

    // cosseno do ângulo em o, entre as direções o->a e o->b
    private fun cosAngle(o: Pt, a: Pt, b: Pt): Double {
        val dot = (a.x - o.x) * (b.x - o.x) + (a.y - o.y) * (b.y - o.y)
        return dot / sqrt(sqLen(o, a) * sqLen(o, b))
    }

    private fun ccw(a: Pt, b: Pt, c: Pt): Boolean {
        val cw = (c.y - a.y) * (b.x - a.x) - (b.y - a.y) * (c.x - a.x)
        return if (cw > 0) true else cw >= 0
    }

    private fun segmentsCross(a: Pt, b: Pt, c: Pt, d: Pt) =
        ccw(a, c, d) != ccw(b, c, d) && ccw(a, b, c) != ccw(a, b, d)

    private fun intersect(a: Pt, b: Pt, ring: List<Pt>): Boolean {
        for (i in 0 until ring.size - 1) {
            val c = ring[i]
            val d = ring[i + 1]
            if (a == c || a == d) continue
            if (segmentsCross(a, b, c, d)) return true
        }
        return false
    }

    // Andrew's monotone chain; devolve anel fechado
    private fun convexHull(sorted: List<Pt>): List<Pt> {
        fun cross(o: Pt, a: Pt, b: Pt) = (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
        val lower = ArrayList<Pt>()
        for (p in sorted) {
            while (lower.size >= 2 && cross(lower[lower.size - 2], lower[lower.size - 1], p) <= 0) lower.removeAt(lower.size - 1)
            lower.add(p)
        }
        val upper = ArrayList<Pt>()
        for (p in sorted.asReversed()) {
            while (upper.size >= 2 && cross(upper[upper.size - 2], upper[upper.size - 1], p) <= 0) upper.removeAt(upper.size - 1)
            upper.add(p)
        }
        lower.removeAt(lower.size - 1)
        upper.removeAt(upper.size - 1)
        val ring = ArrayList<Pt>(lower + upper)
        ring.add(ring[0])
        return ring
    }

    private class Grid(points: List<Pt>, private val cell: Double) {
        private val cells = HashMap<Long, MutableList<Pt>>()

        private fun cx(x: Double) = floor(x / cell).toInt()
        private fun key(i: Int, j: Int) = (i.toLong() shl 32) xor (j.toLong() and 0xffffffffL)

        init { points.forEach { cells.getOrPut(key(cx(it.x), cx(it.y))) { ArrayList() }.add(it) } }

        fun remove(p: Pt) { cells[key(cx(p.x), cx(p.y))]?.remove(p) }

        fun extend(b: DoubleArray, scale: Int) = doubleArrayOf(
            b[0] - scale * cell, b[1] - scale * cell, b[2] + scale * cell, b[3] + scale * cell
        )

        fun range(b: DoubleArray): List<Pt> {
            val out = ArrayList<Pt>()
            for (i in cx(b[0])..cx(b[2])) for (j in cx(b[1])..cx(b[3])) {
                cells[key(i, j)]?.let { out.addAll(it) }
            }
            return out
        }
    }
}
