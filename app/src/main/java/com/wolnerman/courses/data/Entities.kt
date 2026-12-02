package com.wolnerman.courses.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.wolnerman.courses.ListItem
import com.wolnerman.courses.Product

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barcode: String?,
    val name: String,
    val brand: String?,
    val category: String?,
    val aisle: String?,
    val shelf: String?,
    val position: String?,
    val price: Double?,
    val usualQuantity: Double?,
    val passageOrder: Int?,
    val photo: String?,
    val notes: String?,
) {
    fun toProduct() = Product(id, barcode, name, brand, category, aisle, shelf, position, price, usualQuantity, passageOrder, photo, notes)

    companion object {
        fun from(p: Product) = ProductEntity(p.id, p.barcode, p.name, p.brand, p.category, p.aisle, p.shelf, p.position, p.price, p.usualQuantity, p.passageOrder, p.photo, p.notes)
    }
}

@Entity(tableName = "list_items", indices = [Index(value = ["productId"], unique = true)])
data class ListItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val quantity: Double,
    val checked: Boolean,
) {
    fun toItem() = ListItem(id, productId, quantity, checked)

    companion object {
        fun from(it: ListItem) = ListItemEntity(it.id, it.productId, it.quantity, it.checked)
    }
}
