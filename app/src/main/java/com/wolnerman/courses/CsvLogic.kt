package com.wolnerman.courses

/**
 * Import / export CSV de la base produits.
 * Séparateurs « ; » et « , », UTF-8 (BOM accepté), décimales avec virgule ou point.
 */
object CsvLogic {

    data class ImportReport(
        val added: Int = 0,
        val updated: Int = 0,
        val skipped: Int = 0,
        val errors: List<String> = emptyList(),
        val products: List<Product> = emptyList(),
    )

    private val KNOWN = CSV_HEADER_LIST

    fun detectSeparator(headerLine: String): Char {
        val s = headerLine.trim().removePrefix("\uFEFF")
        val semi = s.count { it == ';' }
        val comma = s.count { it == ',' }
        return if (semi >= 1 && semi >= comma) ';' else ','
    }

    fun parseLine(line: String, sep: Char): List<String> {
        val out = ArrayList<String>()
        val buf = StringBuilder()
        var i = 0
        var inQuotes = false
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        buf.append('"'); i++
                    } else inQuotes = !inQuotes
                }
                c == sep && !inQuotes -> {
                    out += buf.toString(); buf.setLength(0)
                }
                c == '\r' && !inQuotes -> { /* ignore */ }
                else -> buf.append(c)
            }
            i++
        }
        out += buf.toString()
        return out
    }

    fun parseNumber(raw: String?): Double? {
        val s = raw?.trim()?.ifEmpty { return null } ?: return null
        val n = s.replace(" ", "").replace(',', '.')
        return n.toDoubleOrNull()
    }

    fun parseInt(raw: String?): Int? = parseNumber(raw)?.toInt()

    fun parseLong(raw: String?): Long? {
        val s = raw?.trim()?.ifEmpty { return null } ?: return null
        return s.replace(" ", "").replace(',', '.').substringBefore('.').toLongOrNull()
    }

    /** Mappe les entêtes (accents / casse ignorés) vers les noms canoniques. */
    fun mapHeaders(cells: List<String>): Map<String, Int> {
        val aliases = mapOf(
            "id" to "id",
            "code_barres" to "code_barres", "codebarres" to "code_barres", "code barre" to "code_barres",
            "ean" to "code_barres", "barcode" to "code_barres",
            "nom_produit" to "nom_produit", "nom" to "nom_produit", "produit" to "nom_produit",
            "marque" to "marque", "brand" to "marque",
            "categorie" to "categorie", "catégorie" to "categorie",
            "allee" to "allee", "allée" to "allee",
            "rayon" to "rayon",
            "position" to "position",
            "prix" to "prix", "price" to "prix",
            "quantite_habituelle" to "quantite_habituelle", "quantité_habituelle" to "quantite_habituelle",
            "quantite" to "quantite_habituelle",
            "ordre_de_passage" to "ordre_de_passage", "ordre" to "ordre_de_passage",
            "photo" to "photo",
            "notes" to "notes", "note" to "notes",
        )
        val out = mutableMapOf<String, Int>()
        cells.forEachIndexed { i, raw ->
            val key = fold(raw).replace(" ", "_").replace("-", "_")
            val canon = aliases[key] ?: aliases[fold(raw)] ?: KNOWN.firstOrNull { fold(it) == key }
            if (canon != null && canon !in out) out[canon] = i
        }
        return out
    }

    fun parse(text: String, existing: List<Product> = emptyList()): ImportReport {
        val raw = text.replace("\uFEFF", "").replace("\r\n", "\n").replace("\r", "\n")
        val lines = raw.split('\n').map { it.trimEnd() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return ImportReport(errors = listOf("Fichier vide."))
        val sep = detectSeparator(lines[0])
        val headerCells = parseLine(lines[0], sep)
        val cols = mapHeaders(headerCells)
        if ("nom_produit" !in cols) {
            return ImportReport(errors = listOf("Entête « nom_produit » introuvable. Attendu : $CSV_HEADERS"))
        }
        val byId = existing.associateBy { it.id }.toMutableMap()
        val byKey = existing.associateBy { dupKey(it) }.toMutableMap()
        var nextId = (existing.maxOfOrNull { it.id } ?: 0L) + 1
        val usedIds = byId.keys.toMutableSet()
        var added = 0; var updated = 0; var skipped = 0
        val errors = mutableListOf<String>()
        val result = existing.toMutableList()

        fun cell(row: List<String>, name: String): String? {
            val i = cols[name] ?: return null
            return row.getOrNull(i)?.trim()?.ifEmpty { null }
        }

        for (n in 1 until lines.size) {
            val row = parseLine(lines[n], sep)
            val name = cell(row, "nom_produit")
            if (name.isNullOrBlank()) {
                errors += "Ligne ${n + 1} : nom de produit manquant."
                skipped++
                continue
            }
            val importedId = parseLong(cell(row, "id"))
            val product = Product(
                id = importedId ?: 0L,
                barcode = cell(row, "code_barres"),
                name = name,
                brand = cell(row, "marque"),
                category = cell(row, "categorie"),
                aisle = cell(row, "allee"),
                shelf = cell(row, "rayon"),
                position = cell(row, "position"),
                price = parseNumber(cell(row, "prix")),
                usualQuantity = parseNumber(cell(row, "quantite_habituelle")),
                passageOrder = parseInt(cell(row, "ordre_de_passage")),
                photo = cell(row, "photo"),
                notes = cell(row, "notes"),
            )
            val existingHit = when {
                importedId != null && importedId in byId -> byId[importedId]
                dupKey(product).second.isNotEmpty() && dupKey(product) in byKey -> byKey[dupKey(product)]
                else -> null
            }
            if (existingHit != null) {
                val merged = product.copy(id = existingHit.id)
                val idx = result.indexOfFirst { it.id == existingHit.id }
                if (idx >= 0) result[idx] = merged
                byId[merged.id] = merged
                byKey.remove(dupKey(existingHit))
                byKey[dupKey(merged)] = merged
                updated++
            } else {
                var id = importedId ?: nextId
                if (id in usedIds) { id = nextId }
                while (id in usedIds) id++
                val inserted = product.copy(id = id)
                result += inserted
                usedIds += id
                byId[id] = inserted
                byKey[dupKey(inserted)] = inserted
                if (id >= nextId) nextId = id + 1
                added++
            }
        }
        return ImportReport(added, updated, skipped, errors, result)
    }

    /** Clé de doublon : code-barres + marque (pliés). Vide si pas de code-barres. */
    fun dupKey(p: Product): Pair<String, String> =
        fold(p.barcode ?: "") to fold(p.brand ?: "")

    fun formatNumber(d: Double?): String {
        if (d == null) return ""
        val s = if (d % 1.0 == 0.0) d.toLong().toString() else String.format(java.util.Locale.US, "%.2f", d).trimEnd('0').trimEnd('.')
        return s.replace('.', ',')
    }

    fun escape(s: String?, sep: Char = ';'): String {
        val v = s ?: return ""
        return if (v.contains(sep) || v.contains('"') || v.contains('\n') || v.contains('\r'))
            "\"" + v.replace("\"", "\"\"") + "\""
        else v
    }

    /** Export UTF-8 avec BOM, séparateur « ; », décimales à la virgule. */
    fun export(products: List<Product>, sep: Char = ';'): String {
        val header = KNOWN.joinToString(sep.toString())
        val rows = products.sortedBy { it.id }.map { p ->
            listOf(
                if (p.id > 0) p.id.toString() else "",
                p.barcode ?: "",
                p.name,
                p.brand ?: "",
                p.category ?: "",
                p.aisle ?: "",
                p.shelf ?: "",
                p.position ?: "",
                formatNumber(p.price),
                formatNumber(p.usualQuantity),
                p.passageOrder?.toString() ?: "",
                p.photo ?: "",
                p.notes ?: "",
            ).joinToString(sep.toString()) { escape(it, sep) }
        }
        return "\uFEFF" + (listOf(header) + rows).joinToString("\r\n") + "\r\n"
    }
}
