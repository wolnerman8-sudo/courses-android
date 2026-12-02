package com.wolnerman.courses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

@Composable
fun ListeScreen(
    onScan: () -> Unit,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    onImport: () -> Unit,
    onOpen: (Product) -> Unit,
) {
    val entries = Store.entries
    val catalogEmpty = Store.products.isEmpty()
    val grouped = SortLogic.groupByCategory(entries, Store.categoryOrder)
    val priced = entries.filter { it.product.price != null }
    val total = priced.sumOf { it.product.price!! * it.item.quantity }
    val missing = entries.size - priced.size

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Liste de courses", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (entries.isNotEmpty()) {
                Text(
                    "Total estimé : ${euro(total)}" + if (missing > 0) "  ·  $missing article(s) sans prix" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = Green,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onScan, modifier = Modifier.weight(1f).height(52.dp)) { Text("Scanner") }
                OutlinedButton(onClick = onSearch, modifier = Modifier.weight(1f).height(52.dp)) {
                    Icon(Icons.Default.Search, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Recherche")
                }
            }
        }
        if (entries.isEmpty()) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (catalogEmpty) {
                    Text("La base de produits est vide. Aucun produit ni prix n’est fourni avec l’application : importe ton fichier CSV, ou ajoute un produit à la main.")
                    Button(onClick = onImport, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Importer un CSV") }
                    OutlinedButton(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Ajouter un produit") }
                } else {
                    Text("Ta liste est vide. Scanne un article en rayon, ou cherche-le dans tes produits.")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                grouped.forEach { (cat, rows) ->
                    item { Text(cat, style = MaterialTheme.typography.titleMedium, color = Green, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
                    items(rows, key = { it.item.id }) { e -> ListRow(e, onOpen) }
                }
                item {
                    val n = entries.count { it.item.checked }
                    if (n > 0) {
                        Button(onClick = { Store.clearChecked() }, modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 8.dp)) {
                            Text("Vider les cochés ($n)")
                        }
                    }
                    Spacer(Modifier.height(48.dp))
                }
            }
        }
    }
}

@Composable
private fun ListRow(e: ListEntry, onOpen: (Product) -> Unit) {
    Card(onClick = { onOpen(e.product) }, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(e.item.checked, onCheckedChange = { Store.setChecked(e.item, it) })
            Column(Modifier.weight(1f)) {
                val deco = if (e.item.checked) TextDecoration.LineThrough else TextDecoration.None
                Text(e.product.name, fontWeight = FontWeight.SemiBold, textDecoration = deco)
                val brand = e.product.brand?.takeIf { it.isNotBlank() }
                val loc = listOfNotNull(e.product.aisle?.let { "allée $it" }, e.product.shelf?.let { "rayon $it" }, e.product.position).joinToString(" · ")
                Text(listOfNotNull(brand, loc.ifBlank { null }).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                val price = e.product.price?.let { "${euro(it)} × ${fmtQty(e.item.quantity)} = ${euro(it * e.item.quantity)}" }
                    ?: "Prix inconnu · qté ${fmtQty(e.item.quantity)}"
                Text(price, style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(onClick = { Store.setQuantity(e.item, e.item.quantity + 1) }) { Text("+") }
                Text(fmtQty(e.item.quantity), fontWeight = FontWeight.Bold)
                TextButton(onClick = { Store.setQuantity(e.item, e.item.quantity - 1) }) { Text("−") }
            }
            IconButton(onClick = { Store.removeItem(e.item) }) { Icon(Icons.Default.Delete, contentDescription = "Retirer") }
        }
    }
}
