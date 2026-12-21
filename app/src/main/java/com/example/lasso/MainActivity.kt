package com.example.lasso

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import java.util.Random

class LassoView(context: Context) : View(context) {
    private val pts = mutableListOf<PointF>()
    private val path = Path()
    private val dots = mutableListOf<PointF>()
    private var selected = listOf<PointF>()
    private val hullPath = Path()
    private var result: String? = null
    private var ok = false
    private val minAreaFactor = 0.3f

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 6f; color = Color.DKGRAY
    }
    private val hullPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 5f; color = Color.rgb(30, 90, 220)
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.GRAY }
    private val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(30, 90, 220) }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 52f }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        dots.clear()
        val r = Random(7)
        val centers = listOf(0.3f to 0.35f, 0.7f to 0.5f, 0.35f to 0.75f)
        for ((fx, fy) in centers) repeat(28) {
            dots.add(PointF(w * fx + r.nextGaussian().toFloat() * w * 0.09f,
                            h * fy + r.nextGaussian().toFloat() * w * 0.09f))
        }
    }

    private fun inside(p: PointF, poly: List<PointF>): Boolean {
        var c = false
        var j = poly.size - 1
        for (i in poly.indices) {
            val a = poly[i]; val b = poly[j]
            if ((a.y > p.y) != (b.y > p.y) &&
                p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) c = !c
            j = i
        }
        return c
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pts.clear(); path.reset(); hullPath.reset(); selected = emptyList(); result = null
                pts.add(PointF(e.x, e.y)); path.moveTo(e.x, e.y)
            }
            MotionEvent.ACTION_MOVE -> { pts.add(PointF(e.x, e.y)); path.lineTo(e.x, e.y) }
            MotionEvent.ACTION_UP -> {
                val area = FloatArray(1)
                ok = isStrokeLasso(pts.toList(), minAreaFactor, area)
                if (ok) {
                    selected = dots.filter { inside(it, pts) }
                    val ring = ConcaveHull.hull(selected.map { Pt(it.x.toDouble(), it.y.toDouble()) }, concavity = 140.0)
                    hullPath.reset()
                    ring.forEachIndexed { i, p ->
                        if (i == 0) hullPath.moveTo(p.x.toFloat(), p.y.toFloat())
                        else hullPath.lineTo(p.x.toFloat(), p.y.toFloat())
                    }
                }
                result = (if (ok) "Laço: ${selected.size} pontos" else "Não é laço") + "  (área ${area[0].toInt()})"
            }
        }
        invalidate()
        return true
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.WHITE)
        for (d in dots) c.drawCircle(d.x, d.y, 9f, if (d in selected) selPaint else dotPaint)
        stroke.color = if (result == null) Color.DKGRAY else if (ok) Color.rgb(0, 140, 60) else Color.rgb(200, 40, 40)
        c.drawPath(path, stroke)
        if (ok) c.drawPath(hullPath, hullPaint)
        text.color = stroke.color
        c.drawText(result ?: "Desenhe um laço em volta dos pontos", 40f, 100f, text)
    }
}

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(LassoView(this))
    }
}
