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

class LassoView(context: Context) : View(context) {
    private val pts = mutableListOf<PointF>()
    private val path = Path()
    private var result: String? = null
    private var ok = false
    private val minAreaFactor = 0.3f

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.DKGRAY
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 56f }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pts.clear(); path.reset(); result = null
                pts.add(PointF(e.x, e.y)); path.moveTo(e.x, e.y)
            }
            MotionEvent.ACTION_MOVE -> {
                pts.add(PointF(e.x, e.y)); path.lineTo(e.x, e.y)
            }
            MotionEvent.ACTION_UP -> {
                val area = FloatArray(1)
                ok = isStrokeLasso(pts.toList(), minAreaFactor, area)
                result = (if (ok) "Laço" else "Não é laço") + "  (área ${area[0].toInt()})"
            }
        }
        invalidate()
        return true
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.WHITE)
        stroke.color = if (result == null) Color.DKGRAY else if (ok) Color.rgb(0, 140, 60) else Color.rgb(200, 40, 40)
        c.drawPath(path, stroke)
        text.color = stroke.color
        c.drawText(result ?: "Desenhe um laço", 40f, 100f, text)
    }
}

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(LassoView(this))
    }
}
