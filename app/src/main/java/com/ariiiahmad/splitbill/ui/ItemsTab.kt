package com.ariiiahmad.splitbill.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ariiiahmad.splitbill.domain.Item
import com.ariiiahmad.splitbill.domain.Rupiah
import java.io.File

@Composable
fun ItemsTab(vm: BillViewModel) {
    val context = LocalContext.current
    val bill by vm.bill.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<Item?>(null) }
    var adding by remember { mutableStateOf(false) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = photoUri
        if (ok && uri != null) vm.scan(uri)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.scan(uri)
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(16.dp, 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = !scanning,
                onClick = {
                    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(dir, "struk.jpg"))
                    photoUri = uri
                    camera.launch(uri)
                },
            ) { Text("Foto Struk") }
            OutlinedButton(
                enabled = !scanning,
                onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            ) { Text("Galeri") }
            OutlinedButton(onClick = { adding = true }) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(4.dp))
                Text("Manual")
            }
        }
        if (scanning) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            Text("Membaca struk...", Modifier.padding(16.dp, 4.dp), style = MaterialTheme.typography.bodySmall)
        }

        if (bill.items.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Belum ada item. Foto struk atau tambah manual.", Modifier.padding(32.dp))
            }
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp, 0.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(bill.items, key = { it.id }) { item ->
                    Card(Modifier.fillMaxWidth().clickable { dialog = item }) {
                        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium)
                                Text("${item.qty} x ${Rupiah.format(item.price)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(Rupiah.format(item.total), style = MaterialTheme.typography.bodyLarge)
                            IconButton(onClick = { vm.removeItem(item.id) }) { Icon(Icons.Default.Delete, "Hapus item") }
                        }
                    }
                }
            }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Subtotal item", style = MaterialTheme.typography.titleMedium)
            Text(Rupiah.format(bill.items.sumOf { it.total }), style = MaterialTheme.typography.titleMedium)
        }
    }

    if (adding || dialog != null) {
        ItemDialog(
            item = dialog,
            onDismiss = { adding = false; dialog = null },
            onSave = { name, price, qty ->
                vm.saveItem(dialog?.id, name, price, qty)
                adding = false
                dialog = null
            },
        )
    }
}

@Composable
private fun ItemDialog(item: Item?, onDismiss: () -> Unit, onSave: (String, Long, Int) -> Unit) {
    var name by remember { mutableStateOf(item?.name ?: "") }
    var price by remember { mutableStateOf(item?.price?.toString() ?: "") }
    var qty by remember { mutableStateOf((item?.qty ?: 1).toString()) }
    val priceValue = price.toLongOrNull()
    val qtyValue = qty.toIntOrNull()
    val valid = name.isNotBlank() && priceValue != null && priceValue > 0 && qtyValue != null && qtyValue > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (item == null) "Tambah item" else "Ubah item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama menu") }, singleLine = true)
                NumberField("Harga satuan (Rp)", price, { price = it })
                NumberField("Jumlah", qty, { qty = it })
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = { onSave(name, priceValue!!, qtyValue!!) }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
