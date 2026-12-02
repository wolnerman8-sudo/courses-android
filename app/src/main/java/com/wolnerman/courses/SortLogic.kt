package com.wolnerman.courses

/** Tri de la liste : ordre_de_passage du produit l'emporte, sinon l'ordre des catégories. */
object SortLogic {

    /** Valeur de passage implicite d'une catégorie (Fruits = 1000, Boulangerie = 2000, …). */
    fun categoryBase(category: String?, categoryOrder: List<String>): Int {
        val i = categoryOrder.indexOfFirst { fold(it) == fold(category ?: "") }
        return if (i >= 0) (i + 1) * 1000 else (categoryOrder.size + 1) * 1000
    }

    /** Clé de tri d'un produit : ordre_de_passage s'il est renseigné, sinon base de la catégorie. */
    fun sortValue(product: Product, categoryOrder: List<String>): Int =
        product.passageOrder ?: categoryBase(product.category, categoryOrder)

    fun sortProducts(products: List<Product>, categoryOrder: List<String>): List<Product> =
        products.sortedWith(
            compareBy<Product> { sortValue(it, categoryOrder) }
                .thenBy { fold(it.category ?: "zzz") }
                .thenBy { fold(it.name) }
                .thenBy { fold(it.brand ?: "") }
                .thenBy { it.id },
        )

    fun sortList(entries: List<ListEntry>, categoryOrder: List<String>): List<ListEntry> {
        val order = sortProducts(entries.map { it.product }, categoryOrder).mapIndexed { i, p -> p.id to i }.toMap()
        return entries.sortedWith(
            compareBy<ListEntry> { order[it.product.id] ?: Int.MAX_VALUE }
                .thenBy { it.item.id },
        )
    }

    /** Regroupe une liste déjà triée, en conservant l'ordre. */
    fun groupByCategory(entries: List<ListEntry>, categoryOrder: List<String>): List<Pair<String, List<ListEntry>>> {
        val sorted = sortList(entries, categoryOrder)
        val groups = LinkedHashMap<String, MutableList<ListEntry>>()
        for (e in sorted) {
            val label = e.product.category?.trim()?.ifEmpty { null } ?: "Sans catégorie"
            groups.getOrPut(label) { mutableListOf() }.add(e)
        }
        return groups.toList()
    }

    /** Fusionne l'ordre enregistré avec les catégories réellement présentes et les catégories par défaut. */
    fun mergeCategoryOrder(saved: List<String>, present: Collection<String?>): List<String> {
        val seen = LinkedHashSet<String>()
        fun add(name: String) {
            val t = name.trim()
            if (t.isEmpty()) return
            if (seen.none { fold(it) == fold(t) }) seen += t
        }
        saved.forEach { add(it) }
        DEFAULT_CATEGORIES.forEach { add(it) }
        present.filterNotNull().forEach { add(it) }
        return seen.toList()
    }

    fun move(order: List<String>, index: Int, delta: Int): List<String> {
        val j = index + delta
        if (index !in order.indices || j !in order.indices) return order
        val m = order.toMutableList()
        val v = m.removeAt(index)
        m.add(j, v)
        return m
    }
}
