package com.wolnerman.courses

/** Ajout / modification manuelle, et « + Autre marque ». */
object ProductEditLogic {

    data class Form(
        val id: Long = 0L,
        val barcode: String = "",
        val name: String = "",
        val brand: String = "",
        val category: String = "",
        val aisle: String = "",
        val shelf: String = "",
        val position: String = "",
        val price: String = "",
        val usualQuantity: String = "",
        val passageOrder: String = "",
        val photo: String = "",
        val notes: String = "",
    )

    fun fromProduct(p: Product) = Form(
        id = p.id,
        barcode = p.barcode ?: "",
        name = p.name,
        brand = p.brand ?: "",
        category = p.category ?: "",
        aisle = p.aisle ?: "",
        shelf = p.shelf ?: "",
        position = p.position ?: "",
        price = p.price?.let { CsvLogic.formatNumber(it) } ?: "",
        usualQuantity = p.usualQuantity?.let { CsvLogic.formatNumber(it) } ?: "",
        passageOrder = p.passageOrder?.toString() ?: "",
        photo = p.photo ?: "",
        notes = p.notes ?: "",
    )

    /** Formulaire prérempli après un scan inconnu. */
    fun fromUnknownBarcode(barcode: String) = Form(barcode = barcode)

    /**
     * Nouvelle fiche de la même dénomination : nom, catégorie et localisation conservés,
     * marque, code-barres, prix, photo et notes laissés vides.
     */
    fun otherBrand(p: Product) = Form(
        name = p.name,
        category = p.category ?: "",
        aisle = p.aisle ?: "",
        shelf = p.shelf ?: "",
        position = p.position ?: "",
    )

    fun otherBrand(form: Form) = Form(
        name = form.name,
        category = form.category,
        aisle = form.aisle,
        shelf = form.shelf,
        position = form.position,
    )

    fun validate(form: Form): String? {
        if (form.name.isBlank()) return "Indique un nom de produit."
        if (form.price.isNotBlank() && CsvLogic.parseNumber(form.price) == null) return "Prix invalide."
        if (form.usualQuantity.isNotBlank() && CsvLogic.parseNumber(form.usualQuantity) == null) return "Quantité habituelle invalide."
        if (form.passageOrder.isNotBlank() && CsvLogic.parseInt(form.passageOrder) == null) return "Ordre de passage invalide."
        return null
    }

    fun toProduct(form: Form): Product? {
        if (validate(form) != null) return null
        return Product(
            id = form.id,
            barcode = blankToNull(form.barcode),
            name = form.name.trim(),
            brand = blankToNull(form.brand),
            category = blankToNull(form.category),
            aisle = blankToNull(form.aisle),
            shelf = blankToNull(form.shelf),
            position = blankToNull(form.position),
            price = CsvLogic.parseNumber(form.price),
            usualQuantity = CsvLogic.parseNumber(form.usualQuantity),
            passageOrder = CsvLogic.parseInt(form.passageOrder),
            photo = blankToNull(form.photo),
            notes = blankToNull(form.notes),
        )
    }

    /** Ajoute ou remplace le produit dans le catalogue (id 0 → nouvel identifiant). */
    fun upsert(catalog: List<Product>, product: Product): List<Product> {
        return if (product.id != 0L && catalog.any { it.id == product.id }) {
            catalog.map { if (it.id == product.id) product else it }
        } else {
            val id = if (product.id != 0L && catalog.none { it.id == product.id }) product.id
            else (catalog.maxOfOrNull { it.id } ?: 0L) + 1
            catalog + product.copy(id = id)
        }
    }
}
