package com.wolnerman.courses

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Recherche publique, sans clé, sur Open Food Facts puis Open Products Facts
 * et Open Beauty Facts. Échec silencieux (timeout court, pas de réseau, 404).
 */
object PhotoFacts {

    const val USER_AGENT = "Courses-Android/1.1 (https://github.com/wolnerman8-sudo/courses-android)"

    private val ENDPOINTS = listOf(
        "https://world.openfoodfacts.org" to "Open Food Facts",
        "https://world.openproductsfacts.org" to "Open Products Facts",
        "https://world.openbeautyfacts.org" to "Open Beauty Facts",
    )

    private const val FIELDS = "product_name,product_name_fr,brands,categories,categories_tags"

    /** Bloquant : à appeler hors du fil principal. Retourne null en cas d'échec. */
    fun lookup(barcodeRaw: String): OnlineGuess? {
        val barcode = barcodeRaw.filter { it.isDigit() }
        if (barcode.length !in 8..14) return null
        for ((base, label) in ENDPOINTS) {
            val result = fetchOne(base, barcode) ?: continue
            if (result === NETWORK_FAIL) return null
            val guess = result as? OnlineGuess ?: continue
            return guess.copy(sourceName = label)
        }
        return null
    }

    fun parseResponse(body: String, sourceName: String = "Open Food Facts"): OnlineGuess? {
        val json = JSONObject(body)
        if (json.optInt("status", 0) != 1 || !json.has("product")) return null
        val p = json.getJSONObject("product")
        val name = p.optString("product_name_fr").ifBlank { p.optString("product_name") }.trim()
            .ifBlank { null }
        val brand = p.optString("brands").split(",")
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
        val catText = p.optString("categories")
        val tags = mutableListOf<String>()
        val arr: JSONArray? = p.optJSONArray("categories_tags")
        if (arr != null) for (i in 0 until arr.length()) tags += arr.optString(i)
        val category = PhotoLabelLogic.mapOffCategory(catText, tags)
        if (name == null && brand == null && category == null) return null
        return OnlineGuess(name = name, brand = brand, category = category, sourceName = sourceName)
    }

    private val NETWORK_FAIL = Any()

    private fun fetchOne(base: String, barcode: String): Any? {
        val url = URL("$base/api/v2/product/$barcode.json?fields=$FIELDS")
        var conn: HttpURLConnection? = null
        return try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
                connectTimeout = 4000
                readTimeout = 5000
                instanceFollowRedirects = true
            }
            val code = conn.responseCode
            if (code == 404) return null
            if (code != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseResponse(body)
        } catch (_: IOException) {
            NETWORK_FAIL
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
