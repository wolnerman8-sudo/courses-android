package com.wolnerman.courses

/** Correspondance au scan et comparaison des prix (marque la moins chère mise en avant). */
object CompareLogic {

    data class UnitPrice(val per: Double, val unit: String) // unit = "kg" ou "L"

    data class Row(
        val product: Product,
        val cheapest: Boolean,
        val unitPrice: UnitPrice?,
    )

    data class Comparison(
        val rows: List<Row>,
        val cheapest: Product?,
        val scanned: Product?,
    )

    /** Lignes du même code-barres, puis toutes les lignes du même nom de produit. */
    fun matchesForScan(barcode: String, catalog: List<Product>): List<Product> {
        val code = fold(barcode)
        if (code.isEmpty()) return emptyList()
        val byCode = catalog.filter { fold(it.barcode ?: "") == code }
        if (byCode.isEmpty()) return emptyList()
        val names = byCode.map { fold(it.name) }.toSet()
        return catalog.filter { p ->
            fold(p.barcode ?: "") == code || fold(p.name) in names
        }.distinctBy { it.id }
    }

    /** Toutes les lignes du même nom (recherche / fiche), quel que soit le code-barres. */
    fun matchesForName(name: String, catalog: List<Product>): List<Product> {
        val n = fold(name)
        if (n.isEmpty()) return emptyList()
        return catalog.filter { fold(it.name) == n }
    }

    fun cheapest(products: List<Product>): Product? =
        products.filter { it.price != null }.minWithOrNull(compareBy<Product> { it.price }.thenBy { it.id })

    fun comparison(products: List<Product>, scannedId: Long? = null): Comparison {
        val min = cheapest(products)?.price
        val rows = products.sortedWith(
            compareBy<Product> { it.price == null }.thenBy { it.price ?: Double.MAX_VALUE }.thenBy { fold(it.brand ?: "") },
        ).map { p ->
            Row(p, cheapest = min != null && p.price == min, unitPrice = unitPrice(p))
        }
        return Comparison(
            rows = rows,
            cheapest = cheapest(products),
            scanned = products.firstOrNull { it.id == scannedId } ?: products.firstOrNull(),
        )
    }

    /**
     * Prix au kilo ou au litre si une contenance est lisible dans le nom ou les notes
     * (« 500 g », « 1,5 L », « 33 cl », « 1 kg »).
     */
    fun unitPrice(p: Product): UnitPrice? {
        val price = p.price ?: return null
        val src = listOfNotNull(p.name, p.notes).joinToString(" ")
        val parsed = parseSize(src) ?: return null
        if (parsed.second <= 0) return null
        return UnitPrice(price / parsed.second, parsed.first)
    }

    /** Retourne (unité kg ou L, quantité en kg ou L). */
    fun parseSize(text: String): Pair<String, Double>? {
        val t = fold(text)
        val re = Regex("""(\d+(?:[.,]\d+)?)\s*(kg|kilo|kilos|g|gr|grammes?|l|litre|litres|cl|ml)\b""")
        val matches = re.findAll(t).toList()
        if (matches.isEmpty()) return null
        // On prend la dernière mention (souvent la contenance, ex. « pack 6 × 1,5 l »)
        val m = matches.last()
        val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        if (n <= 0) return null
        return when (m.groupValues[2]) {
            "kg", "kilo", "kilos" -> "kg" to n
            "g", "gr", "gramme", "grammes" -> "kg" to (n / 1000.0)
            "l", "litre", "litres" -> "L" to n
            "cl" -> "L" to (n / 100.0)
            "ml" -> "L" to (n / 1000.0)
            else -> null
        }
    }
}
