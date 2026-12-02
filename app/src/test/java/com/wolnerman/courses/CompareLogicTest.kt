package com.wolnerman.courses

import org.junit.Assert.*
import org.junit.Test

class CompareLogicTest {

    private val catalog = listOf(
        Product(1, "111", "Lait", "Marque A", price = 1.29, notes = "1 L"),
        Product(2, "222", "Lait", "Marque B", price = 1.09, notes = "1 L"),
        Product(3, "333", "Lait", "Marque C", price = 1.49, notes = "1 L"),
        Product(4, "444", "Pain", "Fournil", price = 1.15),
        Product(5, "111", "Lait", "Marque A bio", price = 1.60, notes = "1 L"), // même code, autre ligne
    )

    @Test fun scanFindsBarcodeThenSameName() {
        val found = CompareLogic.matchesForScan("111", catalog)
        assertEquals(setOf(1L, 2L, 3L, 5L), found.map { it.id }.toSet())
        assertFalse(found.any { it.name == "Pain" })
    }

    @Test fun unknownBarcodeFindsNothing() {
        assertTrue(CompareLogic.matchesForScan("000", catalog).isEmpty())
        assertTrue(CompareLogic.matchesForScan("", catalog).isEmpty())
    }

    @Test fun cheapestBrandIsHighlighted() {
        val cmp = CompareLogic.comparison(catalog.filter { it.name == "Lait" })
        assertEquals("Marque B", cmp.cheapest?.brand)
        assertEquals(1.09, cmp.cheapest?.price)
        val cheapRows = cmp.rows.filter { it.cheapest }
        assertEquals(1, cheapRows.size)
        assertEquals("Marque B", cheapRows.single().product.brand)
        assertTrue(cmp.rows.first().cheapest) // tri : moins chère en tête
    }

    @Test fun unitPricePerLitreAndKilo() {
        val liter = CompareLogic.unitPrice(Product(1, name = "Lait", price = 1.50, notes = "bouteille 1 L"))!!
        assertEquals("L", liter.unit)
        assertEquals(1.50, liter.per, 0.001)
        val pack = CompareLogic.unitPrice(Product(2, name = "Eau pack 6 × 1,5 L", price = 3.00))
        // dernière contenance 1,5 L (pas un calcul de pack entier — on documente cette limite)
        assertEquals("L", pack!!.unit)
        assertEquals(2.0, pack.per, 0.001)
        val half = CompareLogic.unitPrice(Product(3, name = "Farine 500 g", price = 1.00))!!
        assertEquals("kg", half.unit)
        assertEquals(2.0, half.per, 0.001)
        assertNull(CompareLogic.unitPrice(Product(4, name = "Savon", price = 2.00)))
    }
}
