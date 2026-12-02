package com.wolnerman.courses

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import java.nio.charset.Charset

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    var lastReport by remember { mutableStateOf<String?>(null) }

    val importCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                val bytes = input.readBytes()
                val text = decodeUtf8(bytes)
                Store.importCsv(text) { r ->
                    lastReport = "Ajoutés : ${r.added}\nMis à jour : ${r.updated}\nIgnorés : ${r.skipped}" +
                        if (r.errors.isNotEmpty()) "\n" + r.errors.joinToString("\n") else ""
                }
            } ?: Store.say("Impossible d’ouvrir le fichier.")
        } catch (e: Exception) {
            Store.say("Import impossible : ${e.message}")
        }
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(Store.exportCsv().toByteArray(Charsets.UTF_8)) }
            Store.say("Export enregistré.")
        } catch (e: Exception) {
            Store.say("Export impossible : ${e.message}")
        }
    }
    val importZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) Store.importPhotoZip(uri) { r ->
            lastReport = "Photos copiées : ${r.copied}\nDéjà présentes : ${r.skipped}" +
                if (r.errors.isNotEmpty()) "\n" + r.errors.joinToString("\n") else ""
        }
    }
    val importFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: SecurityException) { /* certains fournisseurs n'accordent pas la permission persistante */ }
        val tree = DocumentFile.fromTreeUri(ctx, uri)
        var copied = 0; var skipped = 0
        tree?.listFiles()?.forEach { f ->
            val name = f.name ?: return@forEach
            if (!f.isFile || !Photos.isImageName(name)) return@forEach
            if (Photos.file(ctx, name).exists()) { skipped++; return@forEach }
            ctx.contentResolver.openInputStream(f.uri)?.use { input ->
                if (Photos.importNamed(ctx, name, input)) copied++
            }
        }
        lastReport = "Dossier de photos : $copied copiée(s), $skipped déjà présente(s)."
        Store.say(lastReport!!)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Réglages", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Ordre des catégories (parcours du magasin)", style = MaterialTheme.typography.titleMedium, color = Green)
        Text("Tu peux le réordonner. Si un produit a un ordre de passage, celui-ci l’emporte sur la catégorie.")
        Store.categoryOrder.forEachIndexed { i, name ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}. $name", modifier = Modifier.weight(1f))
                    IconButton(onClick = { Store.moveCategory(i, -1) }, enabled = i > 0) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Monter")
                    }
                    IconButton(onClick = { Store.moveCategory(i, 1) }, enabled = i < Store.categoryOrder.lastIndex) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Descendre")
                    }
                }
            }
        }

        Text("Importer et exporter", style = MaterialTheme.typography.titleMedium, color = Green)
        Text("CSV UTF-8, séparateur « ; » ou « , », décimales avec virgule ou point. Colonnes : $CSV_HEADERS")
        Button(onClick = { importCsv.launch(arrayOf("text/*", "text/csv", "text/comma-separated-values", "*/*")) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Importer un CSV")
        }
        OutlinedButton(onClick = { exportCsv.launch("courses-produits.csv") }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Exporter un CSV")
        }
        OutlinedButton(onClick = { importZip.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Importer un ZIP de photos")
        }
        OutlinedButton(onClick = { importFolder.launch(null) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Importer un dossier de photos")
        }
        lastReport?.let {
            Card(Modifier.fillMaxWidth()) { Text(it, modifier = Modifier.padding(12.dp)) }
        }
        Text("${Store.products.size} produit(s) dans la base, ${Store.items.size} article(s) dans la liste.", style = MaterialTheme.typography.bodySmall)
        Text("Courses v1.0 · données uniquement sur ce téléphone, sans réseau.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(48.dp))
    }
}

private fun decodeUtf8(bytes: ByteArray): String {
    if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
        return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
    }
    return String(bytes, Charset.forName("UTF-8"))
}
