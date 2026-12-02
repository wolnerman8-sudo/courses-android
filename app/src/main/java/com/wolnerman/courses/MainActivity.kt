package com.wolnerman.courses

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CoursesTheme { App() } }
    }
}

private enum class Tab { Liste, Produits, Reglages }

private sealed class Dest {
    data object Tab : Dest()
    data class Fiche(val productId: Long, val scannedId: Long? = null) : Dest()
    data class Form(val form: ProductEditLogic.Form, val title: String) : Dest()
    data class Scan(val forForm: Boolean) : Dest()
}

@Composable
private fun App() {
    var tab by remember { mutableStateOf(Tab.Liste) }
    var dest by remember { mutableStateOf<Dest>(Dest.Tab) }
    var pendingDelete by remember { mutableStateOf<Long?>(null) }
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(Store.notice) {
        val n = Store.notice ?: return@LaunchedEffect
        snack.showSnackbar(n)
        Store.notice = null
    }

    val showBar = dest is Dest.Tab
    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            if (showBar) NavigationBar {
                NavigationBarItem(tab == Tab.Liste, onClick = { tab = Tab.Liste }, icon = { Icon(Icons.Default.ShoppingCart, contentDescription = null) }, label = { Text("Liste") })
                NavigationBarItem(tab == Tab.Produits, onClick = { tab = Tab.Produits }, icon = { Icon(Icons.Default.Search, contentDescription = null) }, label = { Text("Produits") })
                NavigationBarItem(tab == Tab.Reglages, onClick = { tab = Tab.Reglages }, icon = { Icon(Icons.Default.Settings, contentDescription = null) }, label = { Text("Réglages") })
            }
        },
    ) { pad ->
        androidx.compose.foundation.layout.Box(Modifier.padding(pad)) {
            when (val d = dest) {
                Dest.Tab -> when (tab) {
                    Tab.Liste -> ListeScreen(
                        onScan = { dest = Dest.Scan(false) },
                        onSearch = { tab = Tab.Produits },
                        onAdd = { dest = Dest.Form(ProductEditLogic.Form(), "Nouveau produit") },
                        onImport = { tab = Tab.Reglages },
                        onOpen = { dest = Dest.Fiche(it.id) },
                    )
                    Tab.Produits -> ProduitsScreen(
                        onOpen = { dest = Dest.Fiche(it.id) },
                        onAdd = { dest = Dest.Form(ProductEditLogic.Form(), "Nouveau produit") },
                        onScan = { dest = Dest.Scan(false) },
                    )
                    Tab.Reglages -> SettingsScreen()
                }
                is Dest.Fiche -> FicheScreen(
                    productId = d.productId,
                    scannedId = d.scannedId,
                    onBack = { dest = Dest.Tab },
                    onEdit = { dest = Dest.Form(ProductEditLogic.fromProduct(it), "Modifier le produit") },
                    onOtherBrand = { dest = Dest.Form(ProductEditLogic.otherBrand(it), "Autre marque") },
                )
                is Dest.Form -> {
                    BackHandler { dest = Dest.Tab }
                    FormScreen(
                        initial = d.form,
                        title = d.title,
                        onSave = { p ->
                            Store.saveProduct(p) { saved ->
                                Store.say("Produit enregistré.")
                                dest = Dest.Fiche(saved.id)
                            }
                        },
                        onCancel = { dest = Dest.Tab },
                        onScanBarcode = { formBeforeScan = d; dest = Dest.Scan(true) },
                        onDelete = if (d.form.id != 0L) { { id -> pendingDelete = id } } else null,
                        onOtherBrand = { f -> dest = Dest.Form(ProductEditLogic.otherBrand(f), "Autre marque") },
                        onOpenExisting = { dest = Dest.Fiche(it.id) },
                        onOtherBrandExisting = { f -> dest = Dest.Form(f, "Autre marque") },
                    )
                }
                is Dest.Scan -> {
                    BackHandler { dest = if (d.forForm) formBeforeScan ?: Dest.Tab else Dest.Tab }
                    ScanScreen(
                        onCode = { code -> handleScan(code, d.forForm) { dest = it } },
                        onClose = { dest = if (d.forForm) formBeforeScan ?: Dest.Tab else Dest.Tab },
                    )
                }
            }
        }
    }

    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Supprimer ce produit ?") },
            text = { Text("Il sera retiré de la base et de la liste de courses. Cette action est définitive.") },
            confirmButton = {
                TextButton(onClick = {
                    Store.deleteProduct(id)
                    pendingDelete = null
                    dest = Dest.Tab
                    Store.say("Produit supprimé.")
                }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Annuler") } },
        )
    }
}

private var formBeforeScan: Dest.Form? = null

private fun handleScan(code: String, forForm: Boolean, go: (Dest) -> Unit) {
    if (forForm) {
        val prev = formBeforeScan
        val updated = (prev?.form ?: ProductEditLogic.Form()).copy(barcode = code)
        go(Dest.Form(updated, prev?.title ?: "Nouveau produit"))
        return
    }
    val matches = CompareLogic.matchesForScan(code, Store.products)
    if (matches.isEmpty()) {
        go(Dest.Form(ProductEditLogic.fromUnknownBarcode(code), "Ajouter ce produit"))
        Store.say("Aucun produit pour ce code. Tu peux l’ajouter.")
    } else {
        val hit = matches.firstOrNull { fold(it.barcode ?: "") == fold(code) } ?: matches.first()
        Store.addToList(hit)
        Store.say("${hit.name} ajouté à la liste.")
        go(Dest.Fiche(hit.id, hit.id))
    }
}
