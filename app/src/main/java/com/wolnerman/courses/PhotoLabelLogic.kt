package com.wolnerman.courses

/**
 * Analyse prudente d'une photo de produit : marque, nom, code-barres et catégorie.
 * Rien n'est inventé ; un champ incertain reste vide. Les champs déjà saisis
 * ne sont jamais écrasés. Les données en ligne, si elles existent, priment sur l'OCR.
 */
data class PhotoLine(
    val text: String,
    val height: Int? = null,
    val width: Int? = null,
    val top: Int? = null,
)

data class LocalGuess(
    val barcode: String? = null,
    val name: String? = null,
    val brand: String? = null,
    val category: String? = null,
    val nameCandidates: List<String> = emptyList(),
    val brandCandidates: List<String> = emptyList(),
    val rawText: String = "",
)

data class OnlineGuess(
    val name: String? = null,
    val brand: String? = null,
    val category: String? = null,
    val sourceName: String = "Open Food Facts",
)

enum class PhotoFillSource { NONE, PHOTO, ONLINE }

data class PhotoFill(
    val form: ProductEditLogic.Form,
    val source: PhotoFillSource,
    val banner: String,
    val rawText: String,
    val nameCandidates: List<String>,
    val brandCandidates: List<String>,
    val existing: List<Product>,
    val applied: List<String>,
)

object PhotoLabelLogic {

    const val BANNER_PHOTO = "Rempli depuis la photo (hors ligne), vérifie"
    const val BANNER_OFF = "Rempli depuis Open Food Facts, vérifie"
    const val BANNER_KEPT = "Analyse faite (champs déjà remplis, rien n'a été écrasé). Vérifie."
    const val BANNER_EMPTY = "Photo enregistrée. Rien de fiable n'a été lu : complète à la main."

    /**
     * Marques courantes en Martinique et chez Carrefour. Liste volontairement courte
     * et réelle : aucune marque fantaisiste.
     */
    val KNOWN_BRANDS = listOf(
        "Carrefour Bio",
        "Carrefour Classic",
        "Reflets de France",
        "Elle & Vire",
        "La Vache qui rit",
        "Le Petit Marseillais",
        "Head & Shoulders",
        "Ben's Original",
        "Uncle Ben's",
        "Fleury Michon",
        "Paysan Breton",
        "Saint-Moret",
        "Coca-Cola",
        "Cristaline",
        "L'Arbre Vert",
        "William Saurin",
        "Ti Pa Ti",
        "Carrefour",
        "Simpl",
        "Danone",
        "Nestlé",
        "Président",
        "Lactel",
        "Panzani",
        "Lustucru",
        "Didier",
        "Royal",
        "Yoplait",
        "Activia",
        "Actimel",
        "Candia",
        "Andros",
        "Bonduelle",
        "Orangina",
        "Pepsi",
        "Schweppes",
        "Tropicana",
        "Evian",
        "Volvic",
        "Vittel",
        "Perrier",
        "Badoit",
        "Oasis",
        "Lipton",
        "Herta",
        "Barilla",
        "Heinz",
        "Amora",
        "Maggi",
        "Knorr",
        "Bjorg",
        "Harrys",
        "Jacquet",
        "Pasquier",
        "Bonne Maman",
        "Nutella",
        "Ferrero",
        "Kinder",
        "Milka",
        "Lindt",
        "Haribo",
        "Lu",
        "Babybel",
        "Boursin",
        "Kiri",
        "Nescafé",
        "Nesquik",
        "Kellogg's",
        "Colgate",
        "Sensodyne",
        "Signal",
        "Oral-B",
        "Nivea",
        "Dove",
        "Sanex",
        "Palmolive",
        "Gillette",
        "Fructis",
        "Elsève",
        "Dop",
        "Skip",
        "Ariel",
        "Dash",
        "Soupline",
        "Cajoline",
        "Paic",
        "Cif",
        "Ajax",
        "Harpic",
        "Vanish",
        "Lorraine",
    )

    /** Marques trop courtes ou trop banales : seulement si la ligne est essentiellement la marque. */
    private val STRICT_BRANDS = setOf("Royal", "Lu", "Dop", "Skip", "Dash", "Cif", "Ajax", "Paic")

    private val REGULATORY = listOf(
        "ingredients", "ingredients :", "ingredient",
        "valeurs nutritionnelles", "valeur nutritionnelle", "informations nutritionnelles",
        "tableau nutritionnel", "apports nutritionnels",
        "a conserver", "conserver au", "conserver a", "a consommer de preference",
        "best before", "dluo", "dlc", "date de durabilite", "numero de lot", "n de lot", "lot n",
        "fabrique par", "fabrique en", "fabrique a", "fabricant", "elaboré", "elabore",
        "poids net", "net wt", "net weight", "contenu net", "eusc",
        "pour 100 g", "pour 100g", "pour 100 ml", "pour 100ml", "par 100 g",
        "% vnr", "triman", "recyclable", "trier", "point vert",
        "www.", "http://", "https://",
        "allergenes", "allergene", "traces eventuelles",
        "mode d'emploi", "conseils d'utilisation",
        "conditions de conservation",
    )

    fun extract(rawText: String, alreadyBarcode: String? = null, scannedBarcodes: List<String> = emptyList()): LocalGuess =
        extract(
            rawText.replace("\r\n", "\n").split('\n').map { PhotoLine(it.trim()) }.filter { it.text.isNotBlank() },
            alreadyBarcode,
            scannedBarcodes,
        )

    fun extract(
        lines: List<PhotoLine>,
        alreadyBarcode: String? = null,
        scannedBarcodes: List<String> = emptyList(),
    ): LocalGuess {
        val cleaned = lines.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotBlank() }
        val rawText = cleaned.joinToString("\n") { it.text }
        val fromScan = scannedBarcodes.mapNotNull { normalizeBarcode(it) }.distinct()
        val fromText = extractBarcodes(rawText)
        val barcode = normalizeBarcode(alreadyBarcode)
            ?: fromScan.singleOrNull()
            ?: fromText.singleOrNull()
            ?: (fromScan + fromText).distinct().singleOrNull()

        val known = findKnownBrand(cleaned)
        val brand = known ?: prominentBrand(cleaned)
        val name = pickName(cleaned, brand)
        val category = deductCategory(name, brand, cleaned)

        val worthy = worthyLines(cleaned).map { tidy(it.text) }.filter { it.isNotBlank() }.distinct()
        val nameCandidates = worthy.filter { fold(it) != fold(name ?: "") }
        val brandCandidates = (
            listOfNotNull(brand) +
                worthy.filter { looksLikeBrand(it) } +
                KNOWN_BRANDS.filter { b -> cleaned.any { containsBrand(it.text, b) } }
            ).map { tidy(it) }.filter { it.isNotBlank() }.distinct()
            .filter { fold(it) != fold(brand ?: "") }

        return LocalGuess(
            barcode = barcode,
            name = name,
            brand = brand,
            category = category,
            nameCandidates = nameCandidates,
            brandCandidates = brandCandidates,
            rawText = rawText,
        )
    }

    fun apply(
        form: ProductEditLogic.Form,
        local: LocalGuess,
        online: OnlineGuess?,
        catalog: List<Product>,
    ): PhotoFill {
        val sources = mutableListOf<Pair<String, PhotoFillSource>>()
        fun fill(current: String, onlineVal: String?, ocrVal: String?, field: String): String {
            if (current.isNotBlank()) return current
            val o = onlineVal?.trim()?.takeIf { it.isNotEmpty() }
            val l = ocrVal?.trim()?.takeIf { it.isNotEmpty() }
            return when {
                o != null -> {
                    sources += field to PhotoFillSource.ONLINE
                    o
                }
                l != null -> {
                    sources += field to PhotoFillSource.PHOTO
                    l
                }
                else -> current
            }
        }
        val barcode = fill(form.barcode, null, local.barcode, "code-barres")
        val name = fill(form.name, online?.name, local.name, "nom")
        val brand = fill(form.brand, online?.brand, local.brand, "marque")
        val category = fill(form.category, online?.category, local.category, "catégorie")
        val newForm = form.copy(barcode = barcode, name = name, brand = brand, category = category)
        val source = when {
            sources.any { it.second == PhotoFillSource.ONLINE } -> PhotoFillSource.ONLINE
            sources.any { it.second == PhotoFillSource.PHOTO } -> PhotoFillSource.PHOTO
            else -> PhotoFillSource.NONE
        }
        val hadGuess = listOf(local.barcode, local.name, local.brand, local.category, online?.name, online?.brand, online?.category)
            .any { !it.isNullOrBlank() }
        val banner = when (source) {
            PhotoFillSource.ONLINE -> when (val n = online?.sourceName) {
                null, "Open Food Facts" -> BANNER_OFF
                else -> "Rempli depuis $n, vérifie"
            }
            PhotoFillSource.PHOTO -> BANNER_PHOTO
            PhotoFillSource.NONE -> if (hadGuess) BANNER_KEPT else BANNER_EMPTY
        }
        return PhotoFill(
            form = newForm,
            source = source,
            banner = banner,
            rawText = local.rawText,
            nameCandidates = local.nameCandidates,
            brandCandidates = local.brandCandidates,
            existing = findExisting(catalog, barcode, form.id),
            applied = sources.map { it.first },
        )
    }

    fun findExisting(catalog: List<Product>, barcode: String?, currentId: Long): List<Product> {
        val c = normalizeBarcode(barcode) ?: return emptyList()
        return catalog.filter { p ->
            p.id != currentId && normalizeBarcode(p.barcode) == c
        }
    }

    fun deductCategory(name: String?, brand: String?, lines: List<PhotoLine>): String? {
        deductCategory(listOfNotNull(name, brand).joinToString(" "))?.let { return it }
        val pack = worthyLines(lines).joinToString(" ") { it.text }
        return deductCategory(pack)
    }

    fun deductCategory(text: String): String? {
        if (text.isBlank()) return null
        val rules = listOf(
            "Surgelés" to listOf(
                "surgel", "frozen", "creme glacee", "ice cream", "glace vanille", "bac de glace",
            ),
            "Hygiène" to listOf(
                "shampoing", "shampooing", "shampoo", "dentifrice", "toothpaste",
                "gel douche", "deodorant", "deodorisant", "savon", "bain de bouche",
                "apres-rasage", "rasage", "brosse a dents", "serviette hygienique",
                "papier toilette", "coton-tige", "apres shampoing", "soin capillaire",
                "lingette", "creme hydratante", "hygiene",
            ),
            "Entretien" to listOf(
                "lessive", "javel", "liquide vaisselle", "nettoyant", "degraissant",
                "assouplissant", "adoucissant", "desinfectant", "sac poubelle",
                "detartrant", "lave-vitre", "multi-usage", "entretien",
            ),
            "Boissons" to listOf(
                "jus de", "jus d'", "jus", "eau minerale", "eau de source", "eau", "vin",
                "eau gazeuse", "soda", "biere", "cola", "limonade", "nectar",
                "boisson", "sirop", "ice tea", "iced tea", "the glace", "smoothie",
                "energy drink", "boisson energetique", "rhum", "whisky", "champagne",
                "cidre", "tonic", "the vert", "the noir",
            ),
            "Frais / Produits laitiers" to listOf(
                "lait", "yaourt", "yogourt", "yogurt", "yoghurt", "fromage",
                "creme fraiche", "beurre", "fromage blanc", "faisselle", "emmental",
                "camembert", "mozzarella", "comte", "skyr", "dessert lacte",
                "bifidus", "oeuf", "creme dessert", "lait fermente",
            ),
            "Boucherie" to listOf(
                "viande", "boeuf", "porc", "poulet", "dinde", "veau", "agneau",
                "steak", "saucisse", "merguez", "hache", "bacon", "lardons",
                "escalope", "canard", "volaille", "jambon", "chipolata", "boudin",
            ),
            "Boulangerie" to listOf(
                "pain", "baguette", "croissant", "brioche", "viennoiserie",
                "pain de mie", "biscotte", "boulangerie", "pain au chocolat",
                "chocolatine", "chausson",
            ),
            "Épicerie" to listOf(
                "pates", "riz", "conserve", "huile", "vinaigre", "farine", "sucre",
                "sel", "cafe", "cereales", "biscuit", "chocolat", "confiture", "miel",
                "sauce tomate", "couscous", "semoule", "lentille", "pois chiche",
                "haricot sec", "epice", "bouillon", "mayonnaise", "ketchup",
                "moutarde", "spaghetti", "macaroni", "tagliatelle", "basmati",
                "nouille", "gateau", "cookie",
            ),
            "Fruits & Légumes" to listOf(
                "legume", "fruit", "salade", "tomate", "pomme", "banane", "carotte",
                "pomme de terre", "oignon", "ail", "citron", "orange", "avocat",
                "mangue", "ananas", "goyave", "concombre", "poivron", "chou",
                "epinard", "persil", "raisin", "poire", "fraise", "melon", "pasteque",
                "kiwi", "cresson", "endive", "poireau", "courgette", "aubergine",
                "haricot vert", "agrume", "clementine", "peche", "abricot", "prune",
                "cerise", "papaye", "christophine", "igname", "patate douce",
                "giraumon", "laitue",
            ),
        )
        for ((cat, keys) in rules) {
            if (keys.any { hasKeyword(text, it) }) return cat
        }
        return null
    }

    fun mapOffCategory(categories: String?, tags: List<String> = emptyList()): String? {
        val blob = buildString {
            if (!categories.isNullOrBlank()) append(categories).append(' ')
            tags.forEach { append(it.replace('-', ' ').replace(':', ' ')).append(' ') }
        }
        if (blob.isBlank()) return null
        fun hasAny(vararg keys: String) = keys.any { hasKeyword(blob, it) }

        return when {
            hasAny("frozen", "surgel", "ice cream", "glace", "frozen foods", "glacee") -> "Surgelés"
            hasAny(
                "shampoo", "toothpaste", "hygiene", "beauty", "deodorant",
                "shower gel", "body", "oral hygiene", "soap", "shampoing", "dentifrice",
            ) -> "Hygiène"
            hasAny(
                "laundry", "detergent", "bleach", "cleaning", "javel", "lessive",
                "household", "dishwasher", "vaisselle",
            ) -> "Entretien"
            hasAny(
                "beverage", "beverages", "drink", "drinks", "water", "waters",
                "soda", "sodas", "juice", "juices", "beer", "beers", "wine", "wines",
                "boisson", "boissons", "eaux", "jus", "biere",
            ) -> "Boissons"
            hasAny("canned", "conserve", "canned foods", "canned vegetables", "conserves") -> "Épicerie"
            hasAny(
                "dair", "dairies", "milk", "milks", "yogurt", "yoghurt", "yogurts",
                "cheese", "cheeses", "butter", "butters", "cream", "creams",
                "lait", "yaourt", "fromage", "fresh foods", "fermented milk",
            ) -> "Frais / Produits laitiers"
            hasAny("meat", "meats", "poultry", "beef", "pork", "chicken", "viande", "volaille") -> "Boucherie"
            hasAny("bread", "breads", "bakery", "viennoiserie", "baguette", "brioche") -> "Boulangerie"
            hasAny(
                "pasta", "pastas", "rice", "rices", "cereal", "cereals", "grocery",
                "groceries", "pate", "pates", "riz", "epicerie", "spread", "condiment",
                "oil", "flour", "sugar", "breakfast cereals",
            ) -> "Épicerie"
            hasAny("fruit", "fruits", "vegetable", "vegetables", "legume", "legumes", "fresh plant") -> "Fruits & Légumes"
            else -> null
        }
    }

    fun normalizeBarcode(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val digits = raw.filter { it.isDigit() }
        if (digits.length !in setOf(8, 12, 13, 14)) return null
        return if (gtinChecksumOk(digits)) digits else null
    }

    fun extractBarcodes(text: String): List<String> {
        val found = mutableListOf<String>()
        for (line in text.split(Regex("\\r?\\n"))) {
            normalizeBarcode(line)?.let { found += it }
            val compact = line.replace(Regex("[\\s-]"), "")
            Regex("\\d{8}|\\d{12,14}").findAll(compact).forEach { m ->
                normalizeBarcode(m.value)?.let { found += it }
            }
        }
        return found.distinct()
    }

    fun gtinChecksumOk(digits: String): Boolean {
        if (digits.length !in setOf(8, 12, 13, 14) || digits.any { !it.isDigit() }) return false
        val body = digits.dropLast(1).map { it - '0' }
        var sum = 0
        for (i in body.indices) {
            val factor = if ((body.size - i) % 2 == 1) 3 else 1
            sum += body[i] * factor
        }
        val check = (10 - (sum % 10)) % 10
        return check == (digits.last() - '0')
    }

    internal fun hasKeyword(text: String, keyword: String): Boolean {
        val f = normalizeWords(text)
        val k = normalizeWords(keyword)
        if (k.isEmpty()) return false
        val parts = k.split(' ').filter { it.isNotEmpty() }
        if (parts.size > 1) {
            val phrase = parts.joinToString("\\s+") { Regex.escape(it) }
            return Regex("(?<![a-z0-9])$phrase(?![a-z0-9])").containsMatchIn(f)
        }
        return Regex("(?<![a-z0-9])${Regex.escape(k)}(e|s|es|ee|ees)?(?![a-z0-9])").containsMatchIn(f)
    }

    private fun normalizeWords(text: String): String =
        fold(text).replace('-', ' ').replace('\'', ' ').replace('’', ' ')
            .replace(Regex("\\s+"), " ").trim()

    private fun findKnownBrand(lines: List<PhotoLine>): String? {
        data class Hit(val brand: String, val index: Int, val exact: Boolean, val length: Int)
        val hits = mutableListOf<Hit>()
        for ((idx, line) in lines.withIndex()) {
            for (brand in KNOWN_BRANDS) {
                if (!containsBrand(line.text, brand)) continue
                if (brand in STRICT_BRANDS && !isMostlyBrand(line.text, brand)) continue
                hits += Hit(brand, idx, isMostlyBrand(line.text, brand), brand.length)
            }
        }
        if (hits.isEmpty()) return null
        // Ligne égale à la marque, puis ligne plus haute, puis libellé le plus long (Carrefour Bio > Carrefour).
        return hits.sortedWith(
            compareByDescending<Hit> { it.exact }.thenBy { it.index }.thenByDescending { it.length }
        ).first().brand
    }

    internal fun containsBrand(text: String, brand: String): Boolean {
        val f = normalizeWords(text.replace("&", " "))
        val b = normalizeWords(brand.replace("&", " "))
        if (b.isEmpty()) return false
        val compact = f.replace(" ", "")
        val bCompact = b.replace(" ", "")
        if (bCompact.length >= 5 && compact.contains(bCompact)) return true
        return Regex("(?<![a-z0-9])${Regex.escape(b)}(?![a-z0-9])").containsMatchIn(f)
    }

    private fun isMostlyBrand(text: String, brand: String): Boolean {
        val f = normalizeWords(text)
        val b = normalizeWords(brand)
        if (b.isEmpty()) return false
        if (f == b) return true
        val words = f.split(' ')
        return words.size <= 3 && (f == b || f.startsWith("$b "))
    }

    private fun prominentBrand(lines: List<PhotoLine>): String? {
        val candidates = worthyLines(lines).filter { looksLikeBrand(it.text) }
        if (candidates.isEmpty()) return null
        val best = candidates.maxByOrNull { prominence(it) } ?: return null
        // Sans marque connue, n'accepter qu'une ligne vraiment mise en évidence
        // (grande, ou tout en capitales, et courte).
        if (best.height != null) {
            val heights = lines.mapNotNull { it.height }.filter { it > 0 }
            val maxH = heights.maxOrNull() ?: 0
            if (maxH > 0 && best.height < maxH * 0.7) return null
        } else if (!isMostlyCaps(best.text) && candidates.size > 1) {
            return null
        }
        val t = tidy(best.text)
        return t.takeIf { it.length in 2..40 }
    }

    private fun pickName(lines: List<PhotoLine>, brand: String?): String? {
        val worthy = worthyLines(lines)
        if (worthy.isEmpty()) return null
        val notBrand = worthy.filter { line ->
            brand == null || (fold(line.text) != fold(brand) && !isMostlyBrand(line.text, brand))
        }
        val pool = notBrand.ifEmpty { return null }
        if (brand != null) {
            val idx = lines.indexOfFirst { isMostlyBrand(it.text, brand) || fold(it.text) == fold(brand) }
            if (idx >= 0) {
                val after = pool.filter { lines.indexOf(it) > idx }.firstOrNull()
                if (after != null) return tidy(after.text)
            }
        }
        val best = pool.maxByOrNull { prominence(it) } ?: return null
        return tidy(best.text)
    }

    private fun worthyLines(lines: List<PhotoLine>): List<PhotoLine> =
        lines.filter { isWorthy(it.text) }

    internal fun isWorthy(text: String): Boolean {
        val t = text.trim()
        if (t.length < 2 || t.length > 80) return false
        if (isRegulatory(t)) return false
        if (isWeightOnly(t)) return false
        if (normalizeBarcode(t) != null) return false
        if (t.all { it.isDigit() || it.isWhitespace() || it == '-' }) return false
        if (t.count { it.isLetter() } < 2) return false
        return true
    }

    internal fun isRegulatory(text: String): Boolean {
        val f = fold(text)
        return REGULATORY.any { f.contains(fold(it)) }
    }

    internal fun isWeightOnly(text: String): Boolean {
        val f = fold(text).replace(" ", "")
        return Regex("^[e]?\\d+([.,]\\d+)?(g|kg|mg|ml|cl|l|litre|litres|litro)s?$").matches(f) ||
            Regex("^\\d+\\s*x\\s*\\d+([.,]\\d+)?\\s*(g|kg|ml|cl|l)s?$").matches(fold(text)) ||
            Regex("^(poids\\s*net|net\\s*wt\\.?)\\s*:?\\s*\\d+([.,]\\d+)?\\s*(g|kg|ml|cl|l)s?$").matches(fold(text))
    }

    private fun looksLikeBrand(text: String): Boolean {
        val words = text.trim().split(Regex("\\s+"))
        if (words.size > 4) return false
        if (isRegulatory(text) || isWeightOnly(text)) return false
        return text.trim().length in 2..40
    }

    private fun isMostlyCaps(text: String): Boolean {
        val letters = text.filter { it.isLetter() }
        if (letters.length < 3) return false
        return letters.count { it.isUpperCase() } * 10 >= letters.length * 7
    }

    private fun prominence(line: PhotoLine): Double {
        val h = (line.height ?: 0).coerceAtLeast(0).toDouble()
        val caps = if (isMostlyCaps(line.text)) 1.25 else 1.0
        val topBonus = if ((line.top ?: 10_000) < 220) 1.1 else 1.0
        val words = line.text.trim().split(Regex("\\s+")).size
        val wordPenalty = if (words > 5) 0.55 else 1.0
        val base = if (h > 0) h else (80.0 - (line.top ?: 0).coerceAtMost(80))
        return base * caps * topBonus * wordPenalty
    }

    private fun tidy(text: String): String =
        text.trim().replace(Regex("\\s+"), " ")
}
