package com.actiary.data.diet

import com.actiary.domain.DIET_UNIT_GRAM
import com.actiary.domain.DIET_UNIT_SERVING
import com.actiary.domain.FoodCandidate
import com.actiary.domain.FoodSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object OpenFoodFactsClient {
    private const val SEARCH_URL = "https://world.openfoodfacts.org/cgi/search.pl"
    private const val FIELDS = "product_name,product_name_zh,product_name_en,nutriments,serving_size,serving_quantity"
    private const val TIMEOUT_MS = 6000

    // The v2 /api/v2/search endpoint ignores search_terms, so the legacy cgi search is used.
    suspend fun search(query: String, versionName: String, chinese: Boolean): Result<List<FoodCandidate>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val q = URLEncoder.encode(query.trim(), "UTF-8")
                val url = URL("$SEARCH_URL?search_terms=$q&search_simple=1&json=1&page_size=10&fields=$FIELDS")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("User-Agent", "Actiary/$versionName (https://github.com/sanren1/Actiary)")
                }
                try {
                    val code = conn.responseCode
                    if (code !in 200..299) throw IOException("Open Food Facts HTTP $code")
                    parseOffSearch(conn.inputStream.bufferedReader().use { it.readText() }, chinese)
                } finally {
                    conn.disconnect()
                }
            }
        }
}

internal fun parseOffSearch(json: String, chinese: Boolean): List<FoodCandidate> {
    val products = JSONObject(json).optJSONArray("products") ?: return emptyList()
    val preferred = if (chinese) "product_name_zh" else "product_name_en"
    return (0 until products.length()).mapNotNull { i ->
        val p = products.optJSONObject(i) ?: return@mapNotNull null
        val name = listOf(preferred, "product_name").map { p.optString(it).trim() }.firstOrNull { it.isNotEmpty() }
            ?: return@mapNotNull null
        val n = p.optJSONObject("nutriments") ?: return@mapNotNull null
        val per100 = n.optDouble("energy-kcal_100g", 0.0)
        val perServing = n.optDouble("energy-kcal_serving", 0.0)
        when {
            per100 > 0 -> {
                val amount = p.optDouble("serving_quantity", 0.0).takeIf { it > 0 }?.toFloat() ?: 100f
                FoodCandidate(name, Math.round(per100 * amount / 100).toInt(), amount, DIET_UNIT_GRAM, (per100 / 100).toFloat(), FoodSource.ONLINE)
            }
            perServing > 0 ->
                FoodCandidate(name, Math.round(perServing).toInt(), 1f, DIET_UNIT_SERVING, perServing.toFloat(), FoodSource.ONLINE)
            else -> null
        }
    }
}
