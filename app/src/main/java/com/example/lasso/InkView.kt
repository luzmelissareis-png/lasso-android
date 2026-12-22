package com.example.lasso

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.max

enum class Tool { PEN, LASSO, ERASER, MOVE }

/**
 * Tela de desenho. Ferramentas: caneta, laço (seleciona traços), borracha e mover (arrasta a seleção).
 * Equivale, de forma simplificada, ao que CanvasToolPicker + SketchLassoView fazem no app iOS.
 */
class InkView(context: Context) : View(context) {
    var tool: Tool = Tool.PEN
    var onStatus: ((String) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private var strokes = mutableListOf<Stroke>()
    private val history = History<List<Stroke>>(emptyList())
    private val selected = LinkedHashSet<Stroke>()
    private val lassoPts = mutableListOf<PointF>()
    private val lassoPath = Path()
    private val hullPath = Path()
    private var current: Stroke? = null
    private var lastX = 0f
    private var lastY = 0f
    private var changed = false
    private val minAreaFactor = 0.3f

    private val palette = intArrayOf(Color.BLACK, Color.rgb(200, 40, 40), Color.rgb(30, 90, 220), Color.rgb(0, 140, 60),
        context.getColor(R.color.slate), context.getColor(R.color.dark_brown))
    private val paletteNames = arrayOf("preto", "vermelho", "azul", "verde", "ardósia", "marrom")
    private var colorIdx = 0

    private val papers = intArrayOf(R.color.white, R.color.off_white, R.color.cream, R.color.beige,
        R.color.pale_green, R.color.pale_green_light)
    private val paperNames = arrayOf("branco", "gelo", "creme", "bege", "verde claro", "verde suave")
    private var paperIdx = 0

    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    private val hullPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = Color.rgb(30, 90, 220); strokeWidth = 3f * density
        pathEffect = DashPathEffect(floatArrayOf(18f, 10f), 0f)
    }
    private val lassoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = Color.GRAY; strokeWidth = 2f * density
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }

    // ---- ações usadas pela barra de ferramentas ----

    fun undo() { if (history.canUndo()) { restore(history.undo()); status("Desfeito") } else status("Nada para desfazer") }
    fun redo() { if (history.canRedo()) { restore(history.redo()); status("Refeito") } else status("Nada para refazer") }

    fun deleteSelected() {
        if (selected.isEmpty()) { status("Nada selecionado: use o laço"); return }
        val n = selected.size
        strokes.removeAll(selected)
        selected.clear(); hullPath.reset()
        commit(); invalidate()
        status("$n traço(s) apagado(s)")
    }

    fun cycleColor() {
        colorIdx = (colorIdx + 1) % palette.size
        if (selected.isNotEmpty()) {
            selected.forEach { it.color = palette[colorIdx] }
            commit(); invalidate()
        }
        status("Cor: ${paletteNames[colorIdx]}")
    }

    fun cyclePaper() {
        paperIdx = (paperIdx + 1) % papers.size
        invalidate()
        status("Papel: ${paperNames[paperIdx]}")
    }

    // ---- toque ----

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.x
        val y = e.y
        when (tool) {
            Tool.PEN -> when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val s = Stroke(mutableListOf(PointF(x, y)), palette[colorIdx], 4f * density)
                    strokes.add(s); current = s
                }
                MotionEvent.ACTION_MOVE -> current?.pts?.add(PointF(x, y))
                MotionEvent.ACTION_UP -> { if (current != null) commit(); current = null }
            }
            Tool.ERASER -> when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { changed = false; erase(x, y) }
                MotionEvent.ACTION_MOVE -> erase(x, y)
                MotionEvent.ACTION_UP -> { if (changed) { commit(); status("Apagado") } }
            }
            Tool.LASSO -> when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    selected.clear(); hullPath.reset()
                    lassoPts.clear(); lassoPath.reset()
                    lassoPts.add(PointF(x, y)); lassoPath.moveTo(x, y)
                }
                MotionEvent.ACTION_MOVE -> { lassoPts.add(PointF(x, y)); lassoPath.lineTo(x, y) }
                MotionEvent.ACTION_UP -> finishLasso()
            }
            Tool.MOVE -> when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { lastX = x; lastY = y; changed = false }
                MotionEvent.ACTION_MOVE -> {
                    if (selected.isNotEmpty()) {
                        val dx = x - lastX
                        val dy = y - lastY
                        selected.forEach { s -> s.pts.forEach { p -> p.x += dx; p.y += dy } }
                        hullPath.offset(dx, dy)
                        changed = true
                    }
                    lastX = x; lastY = y
                }
                MotionEvent.ACTION_UP -> {
                    if (selected.isEmpty()) status("Nada selecionado: use o laço")
                    else if (changed) { rebuildHull(); commit() }
                }
            }
        }
        invalidate()
        return true
    }

    private fun finishLasso() {
        val area = FloatArray(1)
        val ok = isStrokeLasso(lassoPts.toList(), minAreaFactor, area)
        selected.clear()
        if (ok) {
            strokes.filter { s -> s.pts.count { inside(it, lassoPts) } * 2 > s.pts.size }
                .forEach { selected.add(it) }
        }
        rebuildHull()
        status(if (ok) "Laço: ${selected.size} traço(s) selecionado(s)" else "Não é laço: feche o traço perto do início")
    }

    private fun erase(x: Float, y: Float) {
        val r = 18f * density
        val before = strokes.size
        strokes.removeAll { s -> s.pts.any { hypot(it.x - x, it.y - y) < r } }
        if (strokes.size != before) {
            changed = true
            selected.retainAll(strokes.toSet())
            rebuildHull()
        }
    }

    // ---- estado ----

    private fun commit() { history.push(strokes.map { it.copy() }) }

    private fun restore(list: List<Stroke>) {
        strokes = list.map { it.copy() }.toMutableList()
        selected.clear(); hullPath.reset()
        invalidate()
    }

    private fun status(msg: String) { onStatus?.invoke(msg) }

    private fun inside(p: PointF, poly: List<PointF>): Boolean {
        if (poly.size < 3) return false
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

    private fun rebuildHull() {
        hullPath.reset()
        if (selected.isEmpty()) return
        val all = selected.flatMap { it.pts }
        val step = max(1, all.size / 300)
        val pts = all.filterIndexed { i, _ -> i % step == 0 }.map { Pt(it.x.toDouble(), it.y.toDouble()) }
        val ring = ConcaveHull.hull(pts, concavity = 0.12 * max(width, height))
        ring.forEachIndexed { i, p ->
            if (i == 0) hullPath.moveTo(p.x.toFloat(), p.y.toFloat()) else hullPath.lineTo(p.x.toFloat(), p.y.toFloat())
        }
    }

    // ---- desenho ----

    override fun onDraw(c: Canvas) {
        c.drawColor(context.getColor(papers[paperIdx]))
        for (s in strokes) drawStroke(c, s)
        if (!hullPath.isEmpty) c.drawPath(hullPath, hullPaint)
        if (tool == Tool.LASSO && lassoPts.isNotEmpty() && selected.isEmpty()) c.drawPath(lassoPath, lassoPaint)
    }

    private fun drawStroke(c: Canvas, s: Stroke) {
        inkPaint.color = s.color
        inkPaint.strokeWidth = s.width
        if (s.pts.size == 1) { c.drawPoint(s.pts[0].x, s.pts[0].y, inkPaint); return }
        val p = Path()
        p.moveTo(s.pts[0].x, s.pts[0].y)
        for (i in 1 until s.pts.size) p.lineTo(s.pts[i].x, s.pts[i].y)
        c.drawPath(p, inkPaint)
    }
}
