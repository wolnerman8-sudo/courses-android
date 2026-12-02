package com.wolnerman.courses

import java.text.Normalizer
import java.util.Locale

/** Minuscule, sans accents, espaces normalisés (« Épicerie » → « epicerie »). */
fun fold(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.FRENCH)
        .replace("œ", "oe").replace("æ", "ae")
        .trim().replace(Regex("\\s+"), " ")

fun blankToNull(s: String?): String? = s?.trim()?.ifEmpty { null }

/** Distance d'édition (Damerau-Levenshtein bornée) pour une faute de frappe simple. */
internal fun editDistance(a: String, b: String, max: Int = 2): Int {
    if (kotlin.math.abs(a.length - b.length) > max) return max + 1
    val d = Array(a.length + 1) { IntArray(b.length + 1) }
    for (i in 0..a.length) d[i][0] = i
    for (j in 0..b.length) d[0][j] = j
    for (i in 1..a.length) for (j in 1..b.length) {
        val cost = if (a[i - 1] == b[j - 1]) 0 else 1
        var v = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
        if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = minOf(v, d[i - 2][j - 2] + 1)
        d[i][j] = v
    }
    return d[a.length][b.length]
}
