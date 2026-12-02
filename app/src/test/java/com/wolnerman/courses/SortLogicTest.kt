package com.wolnerman.courses

import org.junit.Assert.*
import org.junit.Test

class SortLogicTest {

    private val order = DEFAULT_CATEGORIES
    private val fruits = Product(1, name = "Banane", category = "Fruits & Légumes")
    private val bread = Product(2, name = "Baguette", category = "Boulangerie")
    private val milk = Product(3, name = "Lait", category = "Frais / Produits laitiers")
    private val inserted = Product(4, name = "Prioritaire", category = "Épicerie", passageOrder = 1500)

    @Test fun categoryOrderWithoutPassage() {
        val sorted = SortLogic.sortProducts(listOf(milk, bread, fruits), order)
        assertEquals(listOf("Banane", "Baguette", "Lait"), sorted.map { it.name })
    }

    @Test fun passageOrderOverridesCategory() {
        // 1500 se place entre Fruits (1000) et Boulangerie (2000)
        val sorted = SortLogic.sortProducts(listOf(bread, inserted, fruits), order)
        assertEquals(listOf("Banane", "Prioritaire", "Baguette"), sorted.map { it.name })
        assertEquals(1500, SortLogic.sortValue(inserted, order))
        assertEquals(1000, SortLogic.sortValue(fruits, order))
        assertEquals(2000, SortLogic.sortValue(bread, order))
    }

    @Test fun listEntriesFollowProductOrder() {
        val entries = listOf(
            ListEntry(ListItem(10, milk.id, 1.0), milk),
            ListEntry(ListItem(11, fruits.id, 2.0), fruits),
            ListEntry(ListItem(12, inserted.id, 1.0), inserted),
        )
        val names = SortLogic.sortList(entries, order).map { it.product.name }
        assertEquals(listOf("Banane", "Prioritaire", "Lait"), names)
    }

    @Test fun moveCategory() {
        val moved = SortLogic.move(listOf("A", "B", "C"), 2, -1)
        assertEquals(listOf("A", "C", "B"), moved)
        assertEquals(listOf("A", "B", "C"), SortLogic.move(listOf("A", "B", "C"), 0, -1))
    }
}
