package com.actiary.data.diet

import com.actiary.domain.FoodSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenFoodFactsClientTest {
    // Trimmed from a real /cgi/search.pl?search_terms=nutella response (fields unrelated to calories removed).
    private val real = """
        {"count":855,"page":1,"page_count":3,"page_size":3,"products":[
        {"product_name":"nutella","serving_quantity":15,
         "nutriments":{"carbohydrates":57.5,"energy":2252,"energy-kcal":539,"energy-kcal_100g":539,
         "energy-kcal_serving":80.8,"energy-kcal_unit":"kcal","energy-kj_100g":2252}},
        {"product_name":"Nutella"}],"skip":0}
    """

    private fun p(body: String) = """{"products":[$body]}"""

    @Test
    fun realResponseKeepsOnlyEntriesWithCalories() {
        val r = parseOffSearch(real, chinese = false).single()
        assertEquals("nutella", r.name)
        assertEquals(81, r.calories)
        assertEquals(15f, r.amount)
        assertEquals("g", r.unit)
        assertEquals(5.39f, r.kcalPerUnit!!, 0.001f)
        assertEquals(FoodSource.ONLINE, r.source)
    }

    @Test
    fun namePicksLanguageThenFallsBack() {
        val n = """"nutriments":{"energy-kcal_100g":100}"""
        val json = p("""{"product_name":"base","product_name_zh":"中","product_name_en":"en",$n},
            {"product_name":"base","product_name_zh":"","product_name_en":"en",$n}""")
        assertEquals(listOf("中", "base"), parseOffSearch(json, chinese = true).map { it.name })
        assertEquals(listOf("en", "en"), parseOffSearch(json, chinese = false).map { it.name })
    }

    @Test
    fun dirtyEntriesAreDropped() {
        val json = p(
            """{"nutriments":{"energy-kcal_100g":100}},
            {"product_name":"nokcal","nutriments":{}},
            {"product_name":"zero","nutriments":{"energy-kcal_100g":0,"energy-kcal_serving":0}},
            {"product_name":"neg","nutriments":{"energy-kcal_100g":-5}},
            {"product_name":"nonutriments"}""",
        )
        assertTrue(parseOffSearch(json, chinese = false).isEmpty())
        assertTrue(parseOffSearch("{}", chinese = false).isEmpty())
    }

    @Test
    fun servingOnlyAndStringValues() {
        val json = p(
            """{"product_name":"bar","nutriments":{"energy-kcal_serving":"210"}},
            {"product_name":"apple","nutriments":{"energy-kcal_100g":"52"}}""",
        )
        val (bar, apple) = parseOffSearch(json, chinese = false)
        assertEquals("serving", bar.unit)
        assertEquals(1f, bar.amount)
        assertEquals(210, bar.calories)
        assertEquals(210f, bar.kcalPerUnit)
        assertEquals(100f, apple.amount)
        assertEquals(52, apple.calories)
        assertEquals(0.52f, apple.kcalPerUnit!!, 0.0001f)
    }
}
