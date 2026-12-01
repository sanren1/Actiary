package com.actiary.domain

import com.actiary.data.db.DietEntryEntity
import com.actiary.data.db.DietHistoryRow
import com.actiary.data.diet.BuiltinFood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DietTest {
    private fun row(name: String, recent: Int, last: Long) =
        DietHistoryRow(name, 100, null, null, null, recent, recent, last)

    @Test
    fun portionCaloriesRounds() {
        assertEquals(174, portionCalories(150f, 1.16f))
        assertEquals(125, portionCalories(0.5f, 250f))
    }

    @Test
    fun rankDietHistoryOrdersByRecentUsesThenLastUsedAndLimits() {
        val ranked = rankDietHistory(listOf(row("a", 1, 9), row("b", 3, 1), row("c", 1, 20)))
        assertEquals(listOf("b", "c", "a"), ranked.map { it.foodName })
        assertEquals(20, rankDietHistory(List(25) { row("f$it", 1, it.toLong()) }).size)
    }

    @Test
    fun dailyDietTotalsSumsPerDay() {
        fun e(day: Long, kcal: Int) = DietEntryEntity(epochDay = day, foodName = "x", calories = kcal, createdAt = 0)
        assertEquals(mapOf(1L to 300, 2L to 50), dailyDietTotals(listOf(e(1, 100), e(1, 200), e(2, 50))))
    }

    private val rice = BuiltinFood("rice", "米饭", "Steamed rice", listOf("白饭"), 116f, "1碗", "1 bowl", 150f)
    private val apple = BuiltinFood("apple", "苹果", "Apple", listOf("apples"), 52f, "1个", "1 piece", 200f)

    @Test
    fun searchMatchesAliasesCaseInsensitively() {
        assertEquals("米饭", searchLocalFoods("白饭", emptyList(), listOf(rice, apple), true).single().name)
        val upper = searchLocalFoods("Apple", emptyList(), listOf(rice, apple), false)
        assertEquals(upper, searchLocalFoods("apple", emptyList(), listOf(rice, apple), false))
        val c = upper.single()
        assertEquals(FoodSource.BUILTIN, c.source)
        assertEquals(104, c.calories)
        assertEquals(200f, c.amount)
        assertEquals("g", c.unit)
        assertEquals(0.52f, c.kcalPerUnit!!, 0.0001f)
    }

    @Test
    fun searchPutsHistoryFirstAndDedupesSameName() {
        val hist = listOf(DietHistoryRow("苹果", 90, 1f, "serving", 90f, 3, 3, 5))
        val r = searchLocalFoods("苹果", hist, listOf(apple, rice), true)
        assertEquals(listOf(FoodSource.HISTORY), r.map { it.source })
        val mixed = searchLocalFoods("果", hist, listOf(rice, apple.copy(id = "x", nameZh = "苹果干", nameEn = "Dried apple")), true)
        assertEquals(listOf("苹果", "苹果干"), mixed.map { it.name })
    }

    @Test
    fun onlineSearchTriggerRules() {
        assertFalse(shouldSearchOnline("a", 0))
        assertTrue(shouldSearchOnline("ab", 0))
        assertTrue(shouldSearchOnline("饭", 0))
        assertFalse(shouldSearchOnline("ab", 1))
        assertFalse(shouldSearchOnline("  ", 0))
    }
}
