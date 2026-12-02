package com.wolnerman.courses

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(
    initial: ProductEditLogic.Form,
    title: String,
    onSave: (Product) -> Unit,
    onCancel: () -> Unit,
    onScanBarcode: () -> Unit,
    onDelete: ((Long) -> Unit)?,
    onOtherBrand: ((ProductEditLogic.Form) -> Unit)?,
    onOpenExisting: ((Product) -> Unit)? = null,
    onOtherBrandExisting: ((ProductEditLogic.Form) -> Unit)? = null,
    incomingBarcode: String? = null,
    incomingPhoto: String? = null,
) {
    var form by remember(initial.id, incomingBarcode, incomingPhoto) {
        mutableStateOf(
            initial.copy(
                barcode = incomingBarcode ?: initial.barcode,
                photo = incomingPhoto ?: initial.photo,
            )
        )
    }
    var error by remember { mutableStateOf<String?>(null) }
    var analyzing by remember { mutableStateOf(false) }
    var fill by remember { mutableStateOf<PhotoFill?>(null) }
    var showRaw by remember { mutableStateOf(false) }
    var duplicateOf by remember { mutableStateOf<List<Product>>(emptyList()) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    fun runAnalyze(photoName: String, current: ProductEditLogic.Form) {
        if (photoName.isBlank() || analyzing) return
        analyzing = true
        scope.launch {
            val file = Photos.file(ctx, photoName)
            val read = try {
                PhotoAnalyzer.read(ctx, file)
            } catch (_: Throwable) {
                PhotoRead()
            }
            val local = PhotoLabelLogic.extract(read.lines, current.barcode, read.barcodes)
            val codeForNet = current.barcode.ifBlank { local.barcode ?: "" }
            val online = if (codeForNet.isNotBlank()) {
                withContext(Dispatchers.IO) { PhotoFacts.lookup(codeForNet) }
            } else null
            val result = PhotoLabelLogic.apply(current.copy(photo = photoName), local, online, Store.products)
            form = result.form
            fill = result
            analyzing = false
            if (result.existing.isNotEmpty()) duplicateOf = result.existing
        }
    }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) Store.attachPhoto(uri) { name -> form = form.copy(photo = name) }
    }
    var cameraFile by remember { mutableStateOf<File?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val src = cameraFile
        if (ok && src != null) {
            Store.attachPhoto(FileProvider.getUriForFile(ctx, "com.wolnerman.courses.fileprovider", src)) { name ->
                val next = form.copy(photo = name)
                form = next
                runAnalyze(name, next)
            }
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = onCancel) { Text("← Annuler") }
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(form.name, { form = form.copy(name = it) }, label = { Text("Nom du produit *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(form.brand, { form = form.copy(brand = it) }, label = { Text("Marque") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(form.barcode, { form = form.copy(barcode = it) }, label = { Text("Code-barres") }, modifier = Modifier.weight(1f), singleLine = true)
            Button(onClick = onScanBarcode, modifier = Modifier.height(56.dp)) { Text("Scan") }
        }
        var catOpen by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(expanded = catOpen, onExpandedChange = { catOpen = it }) {
            OutlinedTextField(
                form.category, { form = form.copy(category = it) },
                label = { Text("Catégorie") }, modifier = Modifier.fillMaxWidth().menuAnchor(),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catOpen) },
            )
            ExposedDropdownMenu(catOpen, onDismissRequest = { catOpen = false }) {
                Store.categoryOrder.forEach { c ->
                    DropdownMenuItem(text = { Text(c) }, onClick = { form = form.copy(category = c); catOpen = false })
                }
            }
        }

        fill?.let { f ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(f.banner, fontWeight = FontWeight.SemiBold)
                    if (f.rawText.isNotBlank()) {
                        TextButton(onClick = { showRaw = !showRaw }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (showRaw) "Masquer le texte lu" else "Voir le texte lu")
                        }
                        if (showRaw) Text(f.rawText, style = MaterialTheme.typography.bodySmall)
                    }
                    if (f.nameCandidates.isNotEmpty()) {
                        Text("Autre nom :", style = MaterialTheme.typography.bodySmall)
                        f.nameCandidates.take(6).forEach { c ->
                            TextButton(onClick = { form = form.copy(name = c) }) { Text(c) }
                        }
                    }
                    if (f.brandCandidates.isNotEmpty()) {
                        Text("Autre marque :", style = MaterialTheme.typography.bodySmall)
                        f.brandCandidates.take(6).forEach { c ->
                            TextButton(onClick = { form = form.copy(brand = c) }) { Text(c) }
                        }
                    }
                }
            }
        }
        if (analyzing) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(modifier = Modifier.height(24.dp))
                Text("Analyse de la photo…")
            }
        }

        OutlinedTextField(form.aisle, { form = form.copy(aisle = it) }, label = { Text("Allée") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(form.shelf, { form = form.copy(shelf = it) }, label = { Text("Rayon") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(form.position, { form = form.copy(position = it) }, label = { Text("Position") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(form.price, { form = form.copy(price = it) }, label = { Text("Prix (€)") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        OutlinedTextField(form.usualQuantity, { form = form.copy(usualQuantity = it) }, label = { Text("Quantité habituelle") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        OutlinedTextField(form.passageOrder, { form = form.copy(passageOrder = it) }, label = { Text("Ordre de passage") }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        OutlinedTextField(form.notes, { form = form.copy(notes = it) }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
        Text("Photo", fontWeight = FontWeight.SemiBold)
        if (form.photo.isNotBlank()) {
            val bmp = remember(form.photo) {
                val f = Photos.file(ctx, form.photo)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            }
            if (bmp != null) Image(bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Fit)
            Text(form.photo, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = {
                val dir = File(ctx.cacheDir, "camera").also { it.mkdirs() }
                val f = File(dir, "capture_${System.currentTimeMillis()}.jpg")
                cameraFile = f
                camera.launch(FileProvider.getUriForFile(ctx, "com.wolnerman.courses.fileprovider", f))
            }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Appareil photo") }
            OutlinedButton(onClick = { gallery.launch("image/*") }, modifier = Modifier.weight(1f).height(52.dp)) { Text("Galerie") }
        }
        OutlinedButton(
            onClick = { runAnalyze(form.photo, form) },
            enabled = form.photo.isNotBlank() && !analyzing,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("🔍 Analyser la photo") }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(onClick = {
            val err = ProductEditLogic.validate(form)
            if (err != null) { error = err; return@Button }
            val p = ProductEditLogic.toProduct(form) ?: return@Button
            onSave(p)
        }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Enregistrer") }
        if (onOtherBrand != null && form.name.isNotBlank()) {
            OutlinedButton(onClick = { onOtherBrand(form) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("+ Autre marque") }
        }
        if (onDelete != null && form.id != 0L) {
            TextButton(onClick = { onDelete(form.id) }, modifier = Modifier.fillMaxWidth()) { Text("Supprimer ce produit") }
        }
        Spacer(Modifier.height(32.dp))
    }

    if (duplicateOf.isNotEmpty()) {
        val first = duplicateOf.first()
        val list = duplicateOf.joinToString("\n") { p ->
            listOfNotNull(p.name, p.brand?.takeIf { it.isNotBlank() }?.let { "($it)" }).joinToString(" ")
        }
        AlertDialog(
            onDismissRequest = { duplicateOf = emptyList() },
            title = { Text("Ce code-barres existe déjà") },
            text = { Text("Un produit avec ce code est déjà dans la base :\n$list\n\nOuvre la fiche existante, ou ajoute une autre marque, plutôt que de créer un doublon.") },
            confirmButton = {
                TextButton(onClick = {
                    val p = first
                    duplicateOf = emptyList()
                    onOpenExisting?.invoke(p)
                }) { Text("Ouvrir la fiche") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val p = first
                        val photo = form.photo
                        duplicateOf = emptyList()
                        (onOtherBrandExisting ?: onOtherBrand)?.invoke(ProductEditLogic.otherBrand(p).copy(photo = photo))
                    }) { Text("+ Autre marque") }
                    TextButton(onClick = { duplicateOf = emptyList() }) { Text("Continuer") }
                }
            },
        )
    }
}
