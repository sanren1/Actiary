package com.actiary.domain

import com.actiary.data.diet.BuiltinFood
import com.actiary.data.db.DietEntryEntity
import com.actiary.data.db.DietHistoryRow
import kotlin.math.roundToInt

const val DIET_UNIT_GRAM = "g"
const val DIET_UNIT_ML = "ml"
const val DIET_UNIT_SERVING = "serving"

fun portionCalories(amount: Float, kcalPerUnit: Float): Int =
    (amount * kcalPerUnit).roundToInt().coerceAtLeast(0)

fun rankDietHistory(rows: List<DietHistoryRow>, limit: Int = 20): List<DietHistoryRow> =
    rows.sortedWith(compareByDescending<DietHistoryRow> { it.recentUses }.thenByDescending { it.lastUsedAt }).take(limit)

fun dailyDietTotals(entries: List<DietEntryEntity>): Map<Long, Int> =
    entries.groupBy { it.epochDay }.mapValues { (_, list) -> list.sumOf { it.calories } }

enum class FoodSource { HISTORY, BUILTIN, ONLINE }

data class FoodCandidate(
    val name: String,
    val calories: Int,
    val amount: Float?,
    val unit: String?,
    val kcalPerUnit: Float?,
    val source: FoodSource,
    val servingGrams: Float? = null,
)

private fun String.normalizedFoodName() = trim().lowercase()

fun searchLocalFoods(
    query: String,
    history: List<DietHistoryRow>,
    builtin: List<BuiltinFood>,
    chinese: Boolean,
): List<FoodCandidate> {
    val q = query.normalizedFoodName()
    if (q.isEmpty()) return emptyList()
    val fromHistory = history.filter { it.foodName.normalizedFoodName().contains(q) }.map {
        FoodCandidate(it.foodName, it.calories, it.amount, it.unit, it.kcalPerUnit, FoodSource.HISTORY)
    }
    val seen = fromHistory.map { it.name.normalizedFoodName() }.toSet()
    val fromBuiltin = builtin.filter { f ->
        (listOf(f.nameZh, f.nameEn) + f.aliases).any { it.normalizedFoodName().contains(q) } &&
            f.nameZh.normalizedFoodName() !in seen && f.nameEn.normalizedFoodName() !in seen
    }.map { f ->
        val name = if (chinese) f.nameZh else f.nameEn
        FoodCandidate(
            name, portionCalories(f.servingGrams, f.kcalPer100g / 100), f.servingGrams, DIET_UNIT_GRAM,
            f.kcalPer100g / 100, FoodSource.BUILTIN, f.servingGrams,
        )
    }
    return fromHistory + fromBuiltin
}

fun shouldSearchOnline(query: String, localCount: Int): Boolean {
    val q = query.trim()
    return localCount == 0 && (q.length >= 2 || q.any { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.HAN })
}
