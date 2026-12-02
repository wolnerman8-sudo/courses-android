package com.wolnerman.courses

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wolnerman.courses.data.AppDb
import com.wolnerman.courses.data.ListItemEntity
import com.wolnerman.courses.data.ProductEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** État de l'application, persisté en Room et SharedPreferences (ordre des catégories). */
object Store {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var app: Context
    private val db get() = AppDb.get(app)

    var products by mutableStateOf<List<Product>>(emptyList()); private set
    var items by mutableStateOf<List<ListItem>>(emptyList()); private set
    var categoryOrder by mutableStateOf(DEFAULT_CATEGORIES); private set
    var ready by mutableStateOf(false); private set
    var notice by mutableStateOf<String?>(null)

    val entries: List<ListEntry>
        get() {
            val map = products.associateBy { it.id }
            return items.mapNotNull { i -> map[i.productId]?.let { ListEntry(i, it) } }
        }

    fun init(ctx: Context) {
        app = ctx.applicationContext
        categoryOrder = loadOrder()
        scope.launch {
            refresh()
            ready = true
        }
    }

    private suspend fun refresh() {
        val p = withContext(Dispatchers.IO) { db.products().all().map { it.toProduct() } }
        val l = withContext(Dispatchers.IO) { db.list().all().map { it.toItem() } }
        products = p
        items = l
        categoryOrder = SortLogic.mergeCategoryOrder(categoryOrder, p.map { it.category })
        saveOrder(categoryOrder)
    }

    private fun prefs() = app.getSharedPreferences("courses_settings", Context.MODE_PRIVATE)

    private fun loadOrder(): List<String> {
        val raw = prefs().getString("category_order", null) ?: return DEFAULT_CATEGORIES
        val saved = raw.split('\u001f').map { it.trim() }.filter { it.isNotEmpty() }
        return if (saved.isEmpty()) DEFAULT_CATEGORIES else saved
    }

    private fun saveOrder(order: List<String>) {
        prefs().edit().putString("category_order", order.joinToString("\u001f")).apply()
    }

    fun updateCategoryOrder(order: List<String>) {
        categoryOrder = SortLogic.mergeCategoryOrder(order, products.map { it.category })
        saveOrder(categoryOrder)
    }

    fun moveCategory(index: Int, delta: Int) {
        updateCategoryOrder(SortLogic.move(categoryOrder, index, delta))
    }

    fun say(msg: String) { notice = msg }

    fun saveProduct(product: Product, onDone: (Product) -> Unit = {}) {
        scope.launch {
            val id = withContext(Dispatchers.IO) {
                val e = ProductEntity.from(product)
                // Room REPLACE with id=0 auto-generates; use 0 for new
                val toWrite = if (product.id == 0L) e.copy(id = 0) else e
                val rowId = db.products().upsert(toWrite)
                if (product.id == 0L) rowId else product.id
            }
            refresh()
            val saved = products.first { it.id == id }
            onDone(saved)
        }
    }

    fun replaceCatalog(newProducts: List<Product>, onDone: () -> Unit = {}) {
        scope.launch {
            withContext(Dispatchers.IO) {
                db.products().deleteAll()
                if (newProducts.isNotEmpty()) db.products().upsertAll(newProducts.map { ProductEntity.from(it) })
            }
            refresh()
            onDone()
        }
    }

    fun deleteProduct(id: Long) {
        scope.launch {
            withContext(Dispatchers.IO) {
                db.list().deleteByProduct(id)
                db.products().delete(id)
            }
            refresh()
        }
    }

    fun addToList(product: Product, quantity: Double? = null) {
        scope.launch {
            val qty = quantity ?: product.usualQuantity ?: 1.0
            withContext(Dispatchers.IO) {
                val existing = db.list().all().firstOrNull { it.productId == product.id }
                if (existing != null) {
                    db.list().update(existing.copy(quantity = existing.quantity + qty, checked = false))
                } else {
                    db.list().upsert(ListItemEntity(productId = product.id, quantity = qty, checked = false))
                }
            }
            refresh()
        }
    }

    fun setQuantity(item: ListItem, quantity: Double) {
        if (quantity <= 0) { removeItem(item); return }
        scope.launch {
            withContext(Dispatchers.IO) { db.list().update(ListItemEntity.from(item.copy(quantity = quantity))) }
            refresh()
        }
    }

    fun setChecked(item: ListItem, checked: Boolean) {
        scope.launch {
            withContext(Dispatchers.IO) { db.list().update(ListItemEntity.from(item.copy(checked = checked))) }
            refresh()
        }
    }

    fun removeItem(item: ListItem) {
        scope.launch {
            withContext(Dispatchers.IO) { db.list().delete(item.id) }
            refresh()
        }
    }

    fun clearChecked() {
        scope.launch {
            withContext(Dispatchers.IO) { db.list().deleteChecked() }
            refresh()
            say("Articles cochés retirés de la liste.")
        }
    }

    fun clearList() {
        scope.launch {
            withContext(Dispatchers.IO) { db.list().deleteAll() }
            refresh()
        }
    }

    fun importCsv(text: String, onDone: (CsvLogic.ImportReport) -> Unit) {
        scope.launch {
            val report = CsvLogic.parse(text, products)
            replaceCatalog(report.products) {
                val extra = if (report.errors.isNotEmpty()) " ${report.errors.size} problème(s)." else ""
                say("Import : ${report.added} ajouté(s), ${report.updated} mis à jour, ${report.skipped} ignoré(s).$extra")
                onDone(report)
            }
        }
    }

    fun exportCsv(): String = CsvLogic.export(products)

    fun importPhotoZip(uri: Uri, onDone: (Photos.ZipReport) -> Unit) {
        scope.launch {
            val report = withContext(Dispatchers.IO) {
                app.contentResolver.openInputStream(uri)?.use { Photos.importZip(app, it) }
                    ?: Photos.ZipReport(0, 0, listOf("Impossible d'ouvrir le fichier."))
            }
            say("Photos : ${report.copied} copiée(s), ${report.skipped} déjà présente(s).")
            onDone(report)
        }
    }

    fun attachPhoto(uri: Uri, onName: (String) -> Unit) {
        scope.launch {
            val name = withContext(Dispatchers.IO) { Photos.saveFromUri(app, uri) }
            if (name != null) onName(name) else say("Impossible d'enregistrer la photo.")
        }
    }
}
