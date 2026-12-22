package com.example.lasso

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val ink = InkView(this)
        val status = TextView(this).apply {
            setPadding(24, 12, 24, 12); textSize = 15f; text = "Caneta: desenhe"
        }
        ink.onStatus = { status.text = it }

        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val toolButtons = LinkedHashMap<Tool, Button>()

        fun refresh() {
            toolButtons.forEach { (t, b) ->
                b.setBackgroundColor(if (t == ink.tool) Color.rgb(190, 215, 255) else Color.rgb(235, 235, 235))
            }
        }

        fun button(label: String, onClick: () -> Unit): Button {
            val b = Button(this)
            b.text = label
            b.setAllCaps(false)
            b.setOnClickListener { onClick() }
            bar.addView(b)
            return b
        }

        fun toolButton(label: String, t: Tool, msg: String) {
            toolButtons[t] = button(label) { ink.tool = t; status.text = msg; refresh() }
        }

        toolButton("Caneta", Tool.PEN, "Caneta: desenhe")
        toolButton("Laço", Tool.LASSO, "Laço: circule os traços")
        toolButton("Borracha", Tool.ERASER, "Borracha: passe sobre os traços")
        toolButton("Mover", Tool.MOVE, "Mover: arraste a seleção")
        button("Desfazer") { ink.undo() }
        button("Refazer") { ink.redo() }
        button("Apagar sel.") { ink.deleteSelected() }
        button("Cor") { ink.cycleColor() }
        button("Papel") { ink.cyclePaper() }
        refresh()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(Color.WHITE)
            addView(HorizontalScrollView(context).apply { addView(bar) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(status,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(ink, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        setContentView(root)
    }
}
