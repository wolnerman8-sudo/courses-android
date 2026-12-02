package com.wolnerman.courses

import org.junit.Assert.*
import org.junit.Test

class CsvLogicTest {

    private val header = "id;code_barres;nom_produit;marque;categorie;allee;rayon;position;prix;quantite_habituelle;ordre_de_passage;photo;notes"

    @Test fun emptyFileOnlyHeadersAddsNothing() {
        val r = CsvLogic.parse(header + "\n")
        assertEquals(0, r.added)
        assertEquals(0, r.products.size)
        assertTrue(r.errors.isEmpty())
    }

    @Test fun semicolonAndFrenchDecimals() {
        val csv = """
            $header
            1;3012345678901;Lait demi-écrémé;Marque A;Frais / Produits laitiers;3;Frais;en bas;1,29;1;4000;lait.jpg;bouteille 1 L
        """.trimIndent()
        val r = CsvLogic.parse(csv)
        assertEquals(1, r.added)
        val p = r.products.single()
        assertEquals(1L, p.id)
        assertEquals("3012345678901", p.barcode)
        assertEquals("Lait demi-écrémé", p.name)
        assertEquals("Marque A", p.brand)
        assertEquals("Frais / Produits laitiers", p.category)
        assertEquals("3", p.aisle)
        assertEquals("Frais", p.shelf)
        assertEquals("en bas", p.position)
        assertEquals(1.29, p.price!!, 0.0)
        assertEquals(1.0, p.usualQuantity!!, 0.0)
        assertEquals(4000, p.passageOrder)
        assertEquals("lait.jpg", p.photo)
        assertEquals("bouteille 1 L", p.notes)
    }

    @Test fun commaSeparatorAndDotDecimals() {
        val csv = "id,code_barres,nom_produit,marque,categorie,allee,rayon,position,prix,quantite_habituelle,ordre_de_passage,photo,notes\n" +
            ",123,Pain,Fournil,Boulangerie,,,,1.15,,,,\n"
        val r = CsvLogic.parse(csv)
        assertEquals(1, r.added)
        assertEquals("Pain", r.products.single().name)
        assertEquals(1.15, r.products.single().price!!, 0.0)
        assertTrue(r.products.single().id > 0)
    }

    @Test fun quotedFieldWithSemicolon() {
        val csv = "$header\n;456;Riz;« Maison »;Épicerie;;;;2,00;;;\"photo.png\";\"cuisson 10 min; long grain\"\n"
        val r = CsvLogic.parse(csv)
        assertEquals("cuisson 10 min; long grain", r.products.single().notes)
    }

    @Test fun duplicateByIdUpdates() {
        val first = CsvLogic.parse("$header\n1;111;Lait;A;Frais;;;;1,00;;;;\n").products
        val second = CsvLogic.parse("$header\n1;111;Lait;A;Frais;;;;0,90;;;;\n", first)
        assertEquals(0, second.added)
        assertEquals(1, second.updated)
        assertEquals(0.90, second.products.single().price!!, 0.0)
        assertEquals(1, second.products.size)
    }

    @Test fun duplicateByBarcodeAndBrandUpdates() {
        val first = CsvLogic.parse("$header\n1;999;Yaourt;Danone;Frais;;;;1,50;;;;\n").products
        val second = CsvLogic.parse("$header\n;999;Yaourt;Danone;Frais;;;;1,20;;;;\n", first)
        assertEquals(1, second.updated)
        assertEquals(0, second.added)
        assertEquals(1.20, second.products.single().price!!, 0.0)
    }

    @Test fun sameNameDifferentBrandIsNotDuplicate() {
        val first = CsvLogic.parse("$header\n1;111;Lait;Marque A;Frais;;;;1,29;;;;\n").products
        val second = CsvLogic.parse("$header\n2;222;Lait;Marque B;Frais;;;;1,09;;;;\n", first)
        assertEquals(1, second.added)
        assertEquals(2, second.products.size)
    }

    @Test fun missingNameIsSkipped() {
        val r = CsvLogic.parse("$header\n1;111;;Marque;;;;1,00;;;;\n")
        assertEquals(1, r.skipped)
        assertEquals(0, r.added)
        assertTrue(r.errors.single().contains("nom"))
    }

    @Test fun exportRoundTrip() {
        val original = listOf(
            Product(3, "123", "Eau", "Source", "Boissons", "8", null, null, 0.45, 6.0, 7000, null, "pack 6 × 1,5 L"),
        )
        val csv = CsvLogic.export(original)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("code_barres"))
        val r = CsvLogic.parse(csv)
        val p = r.products.single()
        assertEquals("Eau", p.name)
        assertEquals(0.45, p.price!!, 0.0)
        assertEquals(6.0, p.usualQuantity!!, 0.0)
        assertEquals(7000, p.passageOrder)
        assertEquals("pack 6 × 1,5 L", p.notes)
    }

    @Test fun templateHasOnlyHeaders() {
        val text = java.io.File("modele-produits.csv").takeIf { it.exists() }?.readText()
            ?: java.io.File("../modele-produits.csv").takeIf { it.exists() }?.readText()
            ?: "id;code_barres;nom_produit;marque;categorie;allee;rayon;position;prix;quantite_habituelle;ordre_de_passage;photo;notes\n"
        val r = CsvLogic.parse(text)
        assertEquals(0, r.added)
        assertEquals(0, r.products.size)
    }
}
