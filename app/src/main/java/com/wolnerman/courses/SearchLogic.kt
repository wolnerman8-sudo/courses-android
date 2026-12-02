package com.wolnerman.courses

/** Recherche de produits : accents ignorés, une faute de frappe simple acceptée. */
object SearchLogic {

    fun tokens(s: String): List<String> =
        fold(s).replace(Regex("[^a-z0-9%]+"), " ").split(' ').filter { it.isNotEmpty() }

    private fun wordMatches(query: String, word: String): Boolean {
        if (word.startsWith(query) || query.startsWith(word) && query.length <= word.length + 1) return true
        if (word.contains(query) && query.length >= 3) return true
        val max = if (minOf(query.length, word.length) <= 3) 1 else 2
        return editDistance(query, word, max) <= (if (query.length <= 3) 1 else minOf(2, max))
    }

    fun matches(query: String, product: Product): Boolean {
        val q = tokens(query)
        if (q.isEmpty()) return true
        val hay = tokens(
            listOfNotNull(product.name, product.brand, product.category, product.barcode, product.notes, product.aisle).joinToString(" "),
        )
        return q.all { token -> hay.any { wordMatches(token, it) } }
    }

    fun filter(catalog: List<Product>, query: String, category: String? = null, categoryOrder: List<String> = DEFAULT_CATEGORIES): List<Product> {
        val cat = category?.let { fold(it) }
        val found = catalog.filter { p ->
            (cat == null || cat.isEmpty() || fold(p.category ?: "") == cat) && matches(query, p)
        }
        return SortLogic.sortProducts(found, categoryOrder)
    }
}
