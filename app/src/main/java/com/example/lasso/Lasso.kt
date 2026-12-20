package com.example.lasso

import android.graphics.PointF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot

const val GAP_MAX = 0.1f
const val TWO_PI = (2 * PI).toFloat()

fun dist(a: PointF, b: PointF) = hypot(a.x - b.x, a.y - b.y)

fun isStrokeLasso(
    pts: List<PointF>,
    minAreaFactor: Float,
    outArea: FloatArray? = null
): Boolean {
    if (pts.size < 2) return false

    val half = pts.size / 2
    var best = -1
    var bestD = 1_000_000f
    for (i in pts.size - 1 downTo half + 1) {
        val d = dist(pts[i], pts[0])
        if (d < bestD) { bestD = d; best = i }
    }
    val end = if (best < 0) pts.size else minOf(pts.size, best + 1)
    val p = pts.subList(0, end)
    if (p.size < 2) { outArea?.set(0, 0f); return false }

    var length = 0f
    var shoe = 0.0
    for (i in p.indices) {
        val a = p[i]
        val b = p[(i + 1) % p.size]
        if (i < p.size - 1) length += dist(a, b)
        shoe += a.x * b.y - b.x * a.y
    }
    val area = abs(shoe).toFloat() * 0.5f
    outArea?.set(0, area)

    if (area <= 0f) return false
    val gap = dist(p.last(), p.first())
    if (gap / length > GAP_MAX) return false

    val perimeter = length + gap
    return area / perimeter >= perimeter / TWO_PI * minAreaFactor
}
