package com.actiary.data.diet

import org.json.JSONArray

data class BuiltinFood(
    val id: String,
    val nameZh: String,
    val nameEn: String,
    val aliases: List<String>,
    val kcalPer100g: Float,
    val servingLabelZh: String,
    val servingLabelEn: String,
    val servingGrams: Float,
)

internal fun parseBuiltinFoods(json: String): List<BuiltinFood> {
    val array = JSONArray(json)
    return List(array.length()) { i ->
        val o = array.getJSONObject(i)
        val aliases = o.getJSONArray("aliases")
        BuiltinFood(
            id = o.getString("id"),
            nameZh = o.getString("nameZh"),
            nameEn = o.getString("nameEn"),
            aliases = List(aliases.length()) { aliases.getString(it) },
            kcalPer100g = o.getDouble("kcalPer100g").toFloat(),
            servingLabelZh = o.getString("servingLabelZh"),
            servingLabelEn = o.getString("servingLabelEn"),
            servingGrams = o.getDouble("servingGrams").toFloat(),
        )
    }
}

class BuiltinFoodCatalog(private val load: () -> String) {
    private val foods by lazy { parseBuiltinFoods(load()) }
    fun all(): List<BuiltinFood> = foods
}
