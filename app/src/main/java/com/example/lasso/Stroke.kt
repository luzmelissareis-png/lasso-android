package com.example.lasso

import android.graphics.PointF

/** Um traço de tinta: pontos, cor e espessura. */
class Stroke(val pts: MutableList<PointF>, var color: Int, val width: Float) {
    fun copy() = Stroke(pts.map { PointF(it.x, it.y) }.toMutableList(), color, width)
}
