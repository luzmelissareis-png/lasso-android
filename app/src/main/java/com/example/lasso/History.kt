package com.example.lasso

/** Histórico de estados para desfazer/refazer. Cada estado é um instantâneo completo. */
class History<T>(initial: T, private val limit: Int = 100) {
    private val states = ArrayList<T>().apply { add(initial) }
    private var i = 0

    val current: T get() = states[i]
    fun canUndo() = i > 0
    fun canRedo() = i < states.size - 1

    fun push(state: T) {
        while (states.size > i + 1) states.removeAt(states.size - 1)
        states.add(state)
        i++
        if (states.size > limit) { states.removeAt(0); i-- }
    }

    fun undo(): T { if (canUndo()) i--; return current }
    fun redo(): T { if (canRedo()) i++; return current }
}
