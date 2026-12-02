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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File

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
    val ctx = LocalContext.current
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) Store.attachPhoto(uri) { form = form.copy(photo = it) }
    }
    var cameraFile by remember { mutableStateOf<File?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val src = cameraFile
        if (ok && src != null) {
            Store.attachPhoto(FileProvider.getUriForFile(ctx, "com.wolnerman.courses.fileprovider", src)) { form = form.copy(photo = it) }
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
}
