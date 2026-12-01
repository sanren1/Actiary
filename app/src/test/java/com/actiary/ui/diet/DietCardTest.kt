package com.actiary.ui.diet

import com.actiary.data.db.DietEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DietCardTest {
    private fun entry(i: Int) = DietEntryEntity(id = i.toLong(), epochDay = 1, foodName = "f$i", calories = i * 100, sortOrder = i, createdAt = 0)

    @Test
    fun capsLinesAndCountsRemainder() {
        val s = dietCardSummary((1..6).map(::entry))
        assertEquals(4, s.lines.size)
        assertEquals(2, s.more)
        assertEquals(2100, s.total)
    }

    @Test
    fun emptyListHasZeroTotal() {
        val s = dietCardSummary(emptyList())
        assertEquals(0, s.total)
        assertTrue(s.lines.isEmpty())
        assertEquals(0, s.more)
    }
}
