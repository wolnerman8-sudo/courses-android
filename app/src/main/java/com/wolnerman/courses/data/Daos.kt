package com.wolnerman.courses.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY id")
    suspend fun all(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(e: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<ProductEntity>)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

@Dao
interface ListDao {
    @Query("SELECT * FROM list_items ORDER BY id")
    suspend fun all(): List<ListItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(e: ListItemEntity): Long

    @Update
    suspend fun update(e: ListItemEntity)

    @Query("DELETE FROM list_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM list_items WHERE productId = :productId")
    suspend fun deleteByProduct(productId: Long)

    @Query("DELETE FROM list_items WHERE checked = 1")
    suspend fun deleteChecked()

    @Query("DELETE FROM list_items")
    suspend fun deleteAll()
}
