package com.wolnerman.courses

import org.junit.Assert.*
import org.junit.Test

class SearchLogicTest {
    private val catalog = listOf(
        Product(1, "123", "Lait demi-écrémé", "Cœur de Fermier", "Frais / Produits laitiers"),
        Product(2, "456", "Baguette", "Fournil", "Boulangerie"),
        Product(3, "789", "Banane", null, "Fruits & Légumes"),
    )

    @Test fun accentsIgnored() {
        val r = SearchLogic.filter(catalog, "lait demi-ecreme")
        assertEquals(listOf(1L), r.map { it.id })
        assertTrue(SearchLogic.matches("coeur de fermier", catalog[0]))
        assertTrue(SearchLogic.matches("ÉPICERIE".lowercase(), Product(9, name = "Riz", category = "Épicerie")).let {
            SearchLogic.matches("epicerie", Product(9, name = "Riz", category = "Épicerie"))
        })
    }

    @Test fun simpleTypoAccepted() {
        assertTrue(SearchLogic.matches("bagete", catalog[1])) // une lettre
        assertTrue(SearchLogic.matches("bananr", catalog[2]))
        assertTrue(SearchLogic.filter(catalog, "bagete").any { it.id == 2L })
    }

    @Test fun categoryFilter() {
        val r = SearchLogic.filter(catalog, "", "Boulangerie")
        assertEquals(listOf(2L), r.map { it.id })
    }

    @Test fun noFalsePositive() {
        assertTrue(SearchLogic.filter(catalog, "xyzzyx").isEmpty())
    }
}
