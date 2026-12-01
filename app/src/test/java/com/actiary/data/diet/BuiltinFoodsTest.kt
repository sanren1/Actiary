package com.actiary.data.diet

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltinFoodsTest {
    private val file = File("src/main/res/raw/builtin_foods.json").takeIf { it.exists() }
        ?: File("app/src/main/res/raw/builtin_foods.json")
    private val foods = BuiltinFoodCatalog { file.readText() }.all()

    @Test
    fun realLibraryIsWellFormed() {
        assertTrue(foods.size in 200..300)
        assertEquals(foods.size, foods.map { it.id }.toSet().size)
        for (f in foods) {
            assertTrue(f.id, f.nameZh.isNotBlank() && f.nameEn.isNotBlank())
            assertTrue(f.id, f.kcalPer100g in 0f..900f)
            assertTrue(f.id, f.servingGrams > 0f)
            assertTrue(f.id, f.servingLabelZh.isNotBlank() && f.servingLabelEn.isNotBlank())
        }
    }

    @Test
    fun parsesEntry() {
        val f = parseBuiltinFoods(
            """[{"id":"a","nameZh":"苹果","nameEn":"Apple","aliases":["apples"],"kcalPer100g":52,
            "servingLabelZh":"1个","servingLabelEn":"1 piece","servingGrams":200}]""",
        ).single()
        assertEquals(BuiltinFood("a", "苹果", "Apple", listOf("apples"), 52f, "1个", "1 piece", 200f), f)
    }
}
