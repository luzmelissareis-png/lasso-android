package com.example.lasso

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryTest {
    @Test fun desfazerERefazer() {
        val h = History(listOf<Int>())
        h.push(listOf(1))
        h.push(listOf(1, 2))
        assertEquals(listOf(1), h.undo())
        assertEquals(listOf(1, 2), h.redo())
    }

    @Test fun pushAposDesfazerDescartaORefazer() {
        val h = History(0)
        h.push(1); h.push(2)
        h.undo()
        h.push(9)
        assertFalse(h.canRedo())
        assertEquals(9, h.current)
    }

    @Test fun noInicioNaoDesfaz() {
        val h = History(0)
        assertFalse(h.canUndo())
        assertEquals(0, h.undo())
    }

    @Test fun limiteDescartaOMaisAntigo() {
        val h = History(0, limit = 3)
        for (k in 1..5) h.push(k)
        assertTrue(h.canUndo())
        h.undo(); h.undo()
        assertFalse(h.canUndo())
        assertEquals(3, h.current)
    }
}
