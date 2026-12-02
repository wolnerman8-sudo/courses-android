package com.wolnerman.courses

import org.junit.Assert.*
import org.junit.Test

class PhotoLabelLogicTest {

    private fun extract(text: String, alreadyBarcode: String? = null, scannedBarcodes: List<String> = emptyList()) =
        PhotoLabelLogic.extract(text, alreadyBarcode, scannedBarcodes)

    @Test fun danoneActiviaYaourt() {
        val g = extract(
            """
            DANONE
            Activia
            Yaourt nature
            125 g
            Ingrédients : lait écrémé, ferments lactiques
            Valeurs nutritionnelles pour 100 g
            """.trimIndent()
        )
        assertEquals("Danone", g.brand)
        assertEquals("Activia", g.name)
        assertEquals("Frais / Produits laitiers", g.category)
        assertTrue(g.nameCandidates.any { it.contains("Yaourt", ignoreCase = true) })
        assertFalse(g.name.equals("125 g", ignoreCase = true))
        assertFalse(g.rawText.isBlank())
    }

    @Test fun carrefourBioMilkPrefersLongerBrand() {
        val g = extract(
            """
            CARREFOUR BIO
            Lait demi-écrémé
            1 L
            """.trimIndent()
        )
        assertEquals("Carrefour Bio", g.brand)
        assertEquals("Lait demi-écrémé", g.name)
        assertEquals("Frais / Produits laitiers", g.category)
    }

    @Test fun panzaniSpaghettiEpicerie() {
        val g = extract(
            """
            PANZANI
            Spaghetti
            500 g
            Ingrédients : semoule de blé dur
            """.trimIndent()
        )
        assertEquals("Panzani", g.brand)
        assertEquals("Spaghetti", g.name)
        assertEquals("Épicerie", g.category)
    }

    @Test fun cocaColaLeavesNameEmptyIfOnlyWeightFollows() {
        val g = extract(
            """
            Coca-Cola
            33 cl
            """.trimIndent()
        )
        assertEquals("Coca-Cola", g.brand)
        assertTrue(g.name.isNullOrBlank())
        assertEquals("Boissons", g.category)
        // La seule ligne pertinente peut être proposée comme nom si l'utilisateur la choisit.
        assertTrue(g.nameCandidates.all { it.contains("Coca", ignoreCase = true) })
    }

    @Test fun tiPaTiJuiceIsBoisson() {
        val g = extract(
            """
            Ti Pa Ti
            Jus d'ananas
            1 L
            """.trimIndent()
        )
        assertEquals("Ti Pa Ti", g.brand)
        assertEquals("Jus d'ananas", g.name)
        assertEquals("Boissons", g.category)
    }

    @Test fun didierKnownBrand() {
        val g = extract("DIDIER\nSirop de canne\n70 cl")
        assertEquals("Didier", g.brand)
        assertEquals("Sirop de canne", g.name)
        assertEquals("Boissons", g.category)
    }

    @Test fun presidentFromage() {
        val g = extract("Président\nCamembert\n250 g")
        assertEquals("Président", g.brand)
        assertEquals("Camembert", g.name)
        assertEquals("Frais / Produits laitiers", g.category)
    }

    @Test fun shampoingIsHygieneEvenWithoutKnownBrand() {
        val g = extract(
            """
            SHAMPOING DOUX
            Cheveux normaux
            250 ml
            """.trimIndent()
        )
        assertEquals("Hygiène", g.category)
        assertTrue(g.name != null || g.brand != null)
    }

    @Test fun lessiveIsEntretien() {
        val g = extract("Skip\nLessive liquide\n1,5 L")
        assertEquals("Skip", g.brand)
        assertEquals("Entretien", g.category)
        assertEquals("Lessive liquide", g.name)
    }

    @Test fun legumesSurgelesWinOverLegumes() {
        val g = extract("Légumes surgelés\nMélange vapeur")
        assertEquals("Surgelés", g.category)
    }

    @Test fun jusOrangeIsBoissonNotFruit() {
        assertEquals("Boissons", PhotoLabelLogic.deductCategory("Jus d'orange"))
        assertEquals("Fruits & Légumes", PhotoLabelLogic.deductCategory("Oranges"))
    }

    @Test fun laitueIsNotLait() {
        assertEquals("Fruits & Légumes", PhotoLabelLogic.deductCategory("Laitue iceberg"))
        assertEquals("Frais / Produits laitiers", PhotoLabelLogic.deductCategory("Lait demi-écrémé"))
    }

    @Test fun categoryKeywords() {
        assertEquals("Frais / Produits laitiers", PhotoLabelLogic.deductCategory("Yaourt aux fruits"))
        assertEquals("Frais / Produits laitiers", PhotoLabelLogic.deductCategory("Fromage blanc 0%"))
        assertEquals("Épicerie", PhotoLabelLogic.deductCategory("Riz basmati"))
        assertEquals("Épicerie", PhotoLabelLogic.deductCategory("Conserve de tomates"))
        assertEquals("Boulangerie", PhotoLabelLogic.deductCategory("Pain de mie complet"))
        assertEquals("Boucherie", PhotoLabelLogic.deductCategory("Steak de bœuf"))
        assertEquals("Boissons", PhotoLabelLogic.deductCategory("Eau minérale"))
        assertEquals("Boissons", PhotoLabelLogic.deductCategory("Bière blonde"))
        assertEquals("Hygiène", PhotoLabelLogic.deductCategory("Dentifrice menthe"))
        assertEquals("Entretien", PhotoLabelLogic.deductCategory("Javel 1 L"))
        assertNull(PhotoLabelLogic.deductCategory("Original recette nature"))
        assertNull(PhotoLabelLogic.deductCategory(""))
    }

    @Test fun mapOffCategories() {
        assertEquals("Frais / Produits laitiers", PhotoLabelLogic.mapOffCategory("Produits laitiers, Yaourts", listOf("en:dairies", "en:yogurts")))
        assertEquals("Boissons", PhotoLabelLogic.mapOffCategory("", listOf("en:beverages", "en:sodas")))
        assertEquals("Boissons", PhotoLabelLogic.mapOffCategory("Jus de fruits", listOf("en:fruit-juices", "en:beverages")))
        assertEquals("Surgelés", PhotoLabelLogic.mapOffCategory("", listOf("en:frozen-foods", "en:frozen-vegetables")))
        assertEquals("Épicerie", PhotoLabelLogic.mapOffCategory("", listOf("en:pastas", "en:cereals-and-potatoes")))
        assertEquals("Épicerie", PhotoLabelLogic.mapOffCategory("", listOf("en:canned-vegetables")))
        assertEquals("Hygiène", PhotoLabelLogic.mapOffCategory("", listOf("en:shampoos", "en:body")))
        assertEquals("Entretien", PhotoLabelLogic.mapOffCategory("", listOf("en:laundry-detergents", "en:cleaning")))
        assertEquals("Boulangerie", PhotoLabelLogic.mapOffCategory("", listOf("en:breads")))
        assertEquals("Boucherie", PhotoLabelLogic.mapOffCategory("", listOf("en:meats", "en:poultry")))
        assertEquals("Fruits & Légumes", PhotoLabelLogic.mapOffCategory("", listOf("en:fresh-fruits", "en:fruits")))
        assertNull(PhotoLabelLogic.mapOffCategory("", emptyList()))
        assertNull(PhotoLabelLogic.mapOffCategory(null, emptyList()))
    }

    @Test fun doesNotOverwriteUserFields() {
        val local = LocalGuess(barcode = "3017620422003", name = "Nutella", brand = "Ferrero", category = "Épicerie", rawText = "NUTELLA")
        val online = OnlineGuess(name = "Pâte à tartiner", brand = "Ferrero", category = "Épicerie")
        val form = ProductEditLogic.Form(
            name = "Mon pot",
            brand = "Déjà saisi",
            barcode = "999",
            category = "Épicerie",
            photo = "photo.jpg",
        )
        val fill = PhotoLabelLogic.apply(form, local, online, emptyList())
        assertEquals("Mon pot", fill.form.name)
        assertEquals("Déjà saisi", fill.form.brand)
        assertEquals("999", fill.form.barcode)
        assertEquals("Épicerie", fill.form.category)
        assertEquals("photo.jpg", fill.form.photo)
        assertTrue(fill.applied.isEmpty())
        assertEquals(PhotoFillSource.NONE, fill.source)
        assertEquals(PhotoLabelLogic.BANNER_KEPT, fill.banner)
    }

    @Test fun onlineOverridesOcrWhenFieldIsBlank() {
        val local = LocalGuess(name = "ABC lu", brand = "Marque OCR", category = "Épicerie", rawText = "ABC")
        val online = OnlineGuess(name = "Lait demi-écrémé", brand = "Lactel", category = "Frais / Produits laitiers", sourceName = "Open Food Facts")
        val fill = PhotoLabelLogic.apply(ProductEditLogic.Form(photo = "x.jpg"), local, online, emptyList())
        assertEquals("Lait demi-écrémé", fill.form.name)
        assertEquals("Lactel", fill.form.brand)
        assertEquals("Frais / Produits laitiers", fill.form.category)
        assertEquals("x.jpg", fill.form.photo)
        assertEquals(PhotoFillSource.ONLINE, fill.source)
        assertEquals(PhotoLabelLogic.BANNER_OFF, fill.banner)
        assertTrue(fill.applied.containsAll(listOf("nom", "marque", "catégorie")))
    }

    @Test fun offlineFillWhenOnlineMissing() {
        val local = LocalGuess(barcode = "3017620422003", name = "Spaghetti", brand = "Panzani", category = "Épicerie", rawText = "PANZANI")
        val fill = PhotoLabelLogic.apply(ProductEditLogic.Form(photo = "p.jpg"), local, null, emptyList())
        assertEquals("Spaghetti", fill.form.name)
        assertEquals("Panzani", fill.form.brand)
        assertEquals("3017620422003", fill.form.barcode)
        assertEquals(PhotoFillSource.PHOTO, fill.source)
        assertEquals(PhotoLabelLogic.BANNER_PHOTO, fill.banner)
    }

    @Test fun emptyAnalysisLeavesFieldsBlankButKeepsPhoto() {
        val fill = PhotoLabelLogic.apply(
            ProductEditLogic.Form(photo = "saved.jpg"),
            LocalGuess(rawText = ""),
            null,
            emptyList(),
        )
        assertEquals("", fill.form.name)
        assertEquals("", fill.form.brand)
        assertEquals("saved.jpg", fill.form.photo)
        assertEquals(PhotoFillSource.NONE, fill.source)
        assertEquals(PhotoLabelLogic.BANNER_EMPTY, fill.banner)
    }

    @Test fun onlineFailureKeepsLocalResult() {
        val local = extract("Lactel\nLait entier\n1 L")
        assertEquals("Lactel", local.brand)
        val fill = PhotoLabelLogic.apply(ProductEditLogic.Form(), local, null, emptyList())
        assertEquals("Lactel", fill.form.brand)
        assertEquals("Lait entier", fill.form.name)
        assertEquals(PhotoFillSource.PHOTO, fill.source)
    }

    @Test fun existingBarcodeIsReportedAndDoesNotDropPhoto() {
        val existing = Product(id = 7, barcode = "3017620422003", name = "Pâte à tartiner", brand = "Ferrero")
        val local = LocalGuess(barcode = "3017620422003", name = "Nutella", brand = "Ferrero", rawText = "NUTELLA")
        val fill = PhotoLabelLogic.apply(ProductEditLogic.Form(photo = "n.jpg"), local, null, listOf(existing))
        assertEquals(1, fill.existing.size)
        assertEquals(7L, fill.existing.single().id)
        assertEquals("n.jpg", fill.form.photo)
        assertEquals("3017620422003", fill.form.barcode)
    }

    @Test fun existingBarcodeIgnoresTheProductBeingEdited() {
        val me = Product(id = 7, barcode = "3017620422003", name = "Pâte à tartiner", brand = "Ferrero")
        val found = PhotoLabelLogic.findExisting(listOf(me), "3017620422003", currentId = 7)
        assertTrue(found.isEmpty())
        val other = PhotoLabelLogic.findExisting(listOf(me), "3017620422003", currentId = 0)
        assertEquals(listOf(me), other)
    }

    @Test fun barcodeFromOcrTextWithValidChecksum() {
        val g = extract(
            """
            NUTELLA
            Ferrero
            3017620422003
            400 g
            """.trimIndent()
        )
        assertEquals("3017620422003", g.barcode)
        assertEquals("Nutella", g.brand)
        assertEquals("Ferrero", g.name)
    }

    @Test fun invalidChecksumBarcodeIsIgnored() {
        val g = extract("Produit\n3017620422000")
        assertNull(g.barcode)
    }

    @Test fun twoDifferentValidBarcodesLeaveBarcodeEmpty() {
        val g = extract("3017620422003\n3270190022534")
        assertNull(g.barcode)
    }

    @Test fun alreadyTypedBarcodePreferredAndScannedAccepted() {
        val typed = extract("PANZANI", alreadyBarcode = "3017620422003")
        assertEquals("3017620422003", typed.barcode)
        val scanned = extract("PANZANI", scannedBarcodes = listOf("3270190022534"))
        assertEquals("3270190022534", scanned.barcode)
        assertNull(PhotoLabelLogic.normalizeBarcode("abc"))
        assertNull(PhotoLabelLogic.normalizeBarcode("123"))
        assertEquals("12345670", PhotoLabelLogic.normalizeBarcode("12345670"))
        assertEquals("012345678905", PhotoLabelLogic.normalizeBarcode("012345678905"))
    }

    @Test fun doesNotInventAFantasyBrand() {
        val g = extract(
            """
            Fabriqué en France
            Poids net 500 g
            Ingrédients : eau, sucre
            """.trimIndent()
        )
        assertNull(g.brand)
        assertTrue(g.name.isNullOrBlank())
        assertNull(g.barcode)
    }

    @Test fun royalOnlyIfLineIsMostlyTheBrand() {
        val hit = extract("Royal\nRiz parfumé\n1 kg")
        assertEquals("Royal", hit.brand)
        assertEquals("Riz parfumé", hit.name)
        assertEquals("Épicerie", hit.category)
        val miss = extract("Pommes Royal Gala\n1 kg")
        assertNotEquals("Royal", miss.brand)
    }

    @Test fun prominentCapsLineCanBeBrandWithoutList() {
        val lines = listOf(
            PhotoLine("MARQUELOCALE", height = 80, top = 10),
            PhotoLine("Biscuits sablés", height = 40, top = 90),
            PhotoLine("200 g", height = 16, top = 140),
        )
        val g = PhotoLabelLogic.extract(lines)
        assertEquals("MARQUELOCALE", g.brand)
        assertEquals("Biscuits sablés", g.name)
        assertEquals("Épicerie", g.category)
    }

    @Test fun parseOpenFoodFactsJson() {
        val body = """
            {"status":1,"product":{
              "product_name":"Whole milk",
              "product_name_fr":"Lait entier",
              "brands":"Lactel, Nestlé",
              "categories":"Produits laitiers, Laits",
              "categories_tags":["en:dairies","en:milks"]
            }}
        """.trimIndent()
        val g = PhotoFacts.parseResponse(body)!!
        assertEquals("Lait entier", g.name)
        assertEquals("Lactel", g.brand)
        assertEquals("Frais / Produits laitiers", g.category)
        assertEquals("Open Food Facts", g.sourceName)
    }

    @Test fun parseOpenFactsStatusZeroIsNull() {
        assertNull(PhotoFacts.parseResponse("""{"status":0}"""))
        val beauty = PhotoFacts.parseResponse(
            """{"status":1,"product":{"product_name":"Shampoing doux","brands":"Dop","categories_tags":["en:shampoos"]}}""",
            "Open Beauty Facts",
        )!!
        assertEquals("Shampoing doux", beauty.name)
        assertEquals("Dop", beauty.brand)
        assertEquals("Hygiène", beauty.category)
        assertEquals("Open Beauty Facts", beauty.sourceName)
    }

    @Test fun productsFactsCleaningMapsToEntretien() {
        val g = PhotoFacts.parseResponse(
            """{"status":1,"product":{"product_name_fr":"Lessive liquide","brands":"Skip","categories_tags":["en:laundry-detergents"]}}""",
            "Open Products Facts",
        )!!
        assertEquals("Lessive liquide", g.name)
        assertEquals("Skip", g.brand)
        assertEquals("Entretien", g.category)
    }

    @Test fun otherBrandFromDuplicateKeepsNameAndClearsBarcode() {
        val existing = Product(7, "3017620422003", "Pâte à tartiner", "Ferrero", "Épicerie", "4", "Épicerie", "milieu")
        val f = ProductEditLogic.otherBrand(existing).copy(photo = "n.jpg")
        assertEquals("Pâte à tartiner", f.name)
        assertEquals("Épicerie", f.category)
        assertEquals("", f.barcode)
        assertEquals("", f.brand)
        assertEquals("n.jpg", f.photo)
        assertEquals(0L, f.id)
    }
}
