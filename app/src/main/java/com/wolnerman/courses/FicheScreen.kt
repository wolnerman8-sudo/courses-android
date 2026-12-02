package com.wolnerman.courses

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun FicheScreen(
    productId: Long,
    scannedId: Long?,
    onBack: () -> Unit,
    onEdit: (Product) -> Unit,
    onOtherBrand: (Product) -> Unit,
) {
    val product = Store.products.firstOrNull { it.id == productId }
    if (product == null) {
        Column(Modifier.padding(16.dp)) {
            Text("Produit introuvable.")
            TextButton(onClick = onBack) { Text("Retour") }
        }
        return
    }
    val peers = CompareLogic.matchesForName(product.name, Store.products)
        .let { if (it.none { p -> p.id == product.id }) it + product else it }
    val cmp = CompareLogic.comparison(peers, scannedId ?: productId)
    val ctx = LocalContext.current

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = onBack) { Text("← Retour") }
        Text(product.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        Text("1. Comparaison des prix", style = MaterialTheme.typography.titleMedium, color = Green)
        if (cmp.rows.size <= 1 && cmp.rows.firstOrNull()?.product?.price == null) {
            Text("Aucun prix enregistré pour ce produit.")
        }
        cmp.rows.forEach { row ->
            val p = row.product
            Card(Modifier.fillMaxWidth().then(if (row.cheapest) Modifier.background(CheapBg) else Modifier)) {
                Column(Modifier.padding(12.dp).then(if (row.cheapest) Modifier.background(CheapBg) else Modifier)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.brand?.ifBlank { "Sans marque" } ?: "Sans marque", fontWeight = if (row.cheapest) FontWeight.Bold else FontWeight.Normal)
                        Text(p.price?.let { euro(it) } ?: "prix inconnu", fontWeight = FontWeight.SemiBold)
                    }
                    if (row.cheapest && p.price != null) Text("Moins chère", color = Green, fontWeight = FontWeight.Bold)
                    row.unitPrice?.let { Text("Soit ${fmtUnitPrice(it)}", style = MaterialTheme.typography.bodySmall) }
                    if (!p.barcode.isNullOrBlank()) Text("Code : ${p.barcode}", style = MaterialTheme.typography.bodySmall)
                    if (p.id != product.id) {
                        TextButton(onClick = { onEdit(p) }) { Text("Voir cette marque") }
                    }
                }
            }
        }

        Text("2. Photo", style = MaterialTheme.typography.titleMedium, color = Green)
        val shown = cmp.scanned ?: product
        val photoName = shown.photo
        if (!photoName.isNullOrBlank()) {
            val bmp = remember(photoName) {
                val f = Photos.file(ctx, photoName)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            }
            if (bmp != null) {
                Image(
                    bmp.asImageBitmap(),
                    contentDescription = shown.name,
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    contentScale = ContentScale.Fit,
                )
            } else Text("Photo « $photoName » introuvable sur le téléphone. Tu peux l’ajouter depuis la fiche d’édition, ou importer un ZIP de photos.")
        } else Text("Pas de photo pour l’instant.")

        Text("3. Localisation", style = MaterialTheme.typography.titleMedium, color = Green)
        val loc = listOfNotNull(
            shown.aisle?.let { "Allée $it" },
            shown.shelf?.let { "Rayon $it" },
            shown.position?.let { "Position $it" },
            shown.category?.let { "Catégorie : $it" },
            shown.passageOrder?.let { "Ordre de passage : $it" },
        )
        if (loc.isEmpty()) Text("Pas de localisation renseignée.")
        else loc.forEach { Text(it) }
        shown.notes?.takeIf { it.isNotBlank() }?.let { Text("Notes : $it") }

        Button(onClick = { Store.addToList(product); Store.say("${product.name} ajouté à la liste.") }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Ajouter à la liste")
        }
        cmp.cheapest?.takeIf { it.id != product.id }?.let { cheap ->
            OutlinedButton(onClick = { Store.addToList(cheap); Store.say("${cheap.brand ?: cheap.name} (moins chère) ajoutée à la liste.") }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Ajouter la moins chère (${cheap.brand ?: "sans marque"})")
            }
        }
        OutlinedButton(onClick = { onEdit(product) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Modifier") }
        OutlinedButton(onClick = { onOtherBrand(product) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("+ Autre marque") }
        Spacer(Modifier.height(24.dp))
    }
}
