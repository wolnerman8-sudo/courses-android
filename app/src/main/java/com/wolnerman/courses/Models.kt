package com.wolnerman.courses

/** Produit de la base locale (une ligne = une marque / un prix). Valeurs pour comparaison et localisation. */
data class Product(
    val id: Long = 0L,
    val barcode: String? = null,
    val name: String,
    val brand: String? = null,
    val category: String? = null,
    val aisle: String? = null,
    val shelf: String? = null,
    val position: String? = null,
    val price: Double? = null,
    val usualQuantity: Double? = null,
    val passageOrder: Int? = null,
    val photo: String? = null,
    val notes: String? = null,
)

/** Ligne de la liste de courses. */
data class ListItem(
    val id: Long = 0L,
    val productId: Long,
    val quantity: Double = 1.0,
    val checked: Boolean = false,
)

data class ListEntry(val item: ListItem, val product: Product)

val DEFAULT_CATEGORIES = listOf(
    "Fruits & Légumes",
    "Boulangerie",
    "Boucherie",
    "Frais / Produits laitiers",
    "Surgelés",
    "Épicerie",
    "Boissons",
    "Hygiène",
    "Entretien",
)

const val CSV_HEADERS = "id,code_barres,nom_produit,marque,categorie,allee,rayon,position,prix,quantite_habituelle,ordre_de_passage,photo,notes"

val CSV_HEADER_LIST = CSV_HEADERS.split(',')
