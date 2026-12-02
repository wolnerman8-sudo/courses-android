package com.wolnerman.courses

import org.junit.Assert.*
import org.junit.Test

class ProductEditLogicTest {

    @Test fun manualAddRequiresNameAndParsesPrice() {
        assertEquals("Indique un nom de produit.", ProductEditLogic.validate(ProductEditLogic.Form()))
        assertEquals("Prix invalide.", ProductEditLogic.validate(ProductEditLogic.Form(name = "Lait", price = "abc")))
        val p = ProductEditLogic.toProduct(
            ProductEditLogic.Form(name = " Lait ", brand = "A", price = "1,29", usualQuantity = "2", passageOrder = "4000", barcode = "111"),
        )!!
        assertEquals("Lait", p.name)
        assertEquals("A", p.brand)
        assertEquals(1.29, p.price!!, 0.0)
        assertEquals(2.0, p.usualQuantity!!, 0.0)
        assertEquals(4000, p.passageOrder)
        assertEquals("111", p.barcode)
    }

    @Test fun upsertAssignsIdAndReplaces() {
        var cat = emptyList<Product>()
        cat = ProductEditLogic.upsert(cat, Product(0, name = "Lait", brand = "A", price = 1.29))
        assertEquals(1, cat.size)
        assertEquals(1L, cat.single().id)
        cat = ProductEditLogic.upsert(cat, Product(1, name = "Lait", brand = "A", price = 1.09))
        assertEquals(1, cat.size)
        assertEquals(1.09, cat.single().price)
        cat = ProductEditLogic.upsert(cat, Product(0, name = "Lait", brand = "B", price = 1.19))
        assertEquals(2, cat.size)
        assertEquals(setOf("A", "B"), cat.map { it.brand }.toSet())
    }

    @Test fun otherBrandCopiesNameCategoryAndLocationOnly() {
        val src = Product(7, "999", "Lait", "Marque A", "Frais / Produits laitiers", "3", "Frais", "bas", 1.29, 1.0, 4000, "lait.jpg", "note")
        val f = ProductEditLogic.otherBrand(src)
        assertEquals("Lait", f.name)
        assertEquals("Frais / Produits laitiers", f.category)
        assertEquals("3", f.aisle)
        assertEquals("Frais", f.shelf)
        assertEquals("bas", f.position)
        assertEquals("", f.brand)
        assertEquals("", f.barcode)
        assertEquals("", f.price)
        assertEquals("", f.photo)
        assertEquals("", f.notes)
        assertEquals(0L, f.id)
        val created = ProductEditLogic.toProduct(f.copy(brand = "Marque B", price = "1,09"))!!
        val cat = ProductEditLogic.upsert(listOf(src), created)
        assertEquals(2, cat.size)
        assertEquals("Marque B", cat.last().brand)
        assertEquals("Lait", cat.last().name)
        assertEquals("3", cat.last().aisle)
        assertNotEquals(7L, cat.last().id)
    }

    @Test fun unknownScanPrefillsBarcode() {
        val f = ProductEditLogic.fromUnknownBarcode("3012345678901")
        assertEquals("3012345678901", f.barcode)
        assertEquals("", f.name)
    }
}
