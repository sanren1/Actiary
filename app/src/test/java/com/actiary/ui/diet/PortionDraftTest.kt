package com.actiary.ui.diet

import com.actiary.domain.DIET_UNIT_GRAM
import com.actiary.domain.DIET_UNIT_SERVING
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortionDraftTest {
    // 2 kcal/g, 150 g serving
    private val draft = PortionDraft(null, "rice", "150", DIET_UNIT_GRAM, 2f, 150f, "300")

    @Test
    fun toggleToServingAndBack() {
        val s = draft.toggledUnit()
        assertEquals(DIET_UNIT_SERVING, s.unit)
        assertEquals("1", s.amountText)
        assertEquals("300", s.kcalText)
        val g = s.withAmount("2").toggledUnit()
        assertEquals(DIET_UNIT_GRAM, g.unit)
        assertEquals("150", g.amountText)
        assertEquals("300", g.kcalText)
    }

    @Test
    fun manualKcalKeptUntilAmountChanges() {
        val edited = draft.copy(kcalText = "250")
        assertEquals("250", edited.kcalText)
        assertEquals("400", edited.withAmount("200").kcalText)
    }

    @Test
    fun invalidAmountBlocksCommit() {
        assertTrue(draft.canCommit)
        assertFalse(draft.withAmount("1.2.3").canCommit)
        assertFalse(draft.withAmount(".").canCommit)
        assertFalse(draft.withAmount("0").canCommit)
        assertTrue(PortionDraft(null, "x", "", null, null, null, "100").canCommit)
    }

    @Test
    fun formatAmountRoundsToOneDecimal() {
        assertEquals("0.3", formatAmount(1f / 3f))
        assertEquals("150", formatAmount(150f))
        assertEquals("1.5", formatAmount(1.5f))
    }
}
