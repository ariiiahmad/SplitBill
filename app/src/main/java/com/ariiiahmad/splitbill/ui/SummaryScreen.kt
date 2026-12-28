package com.ariiiahmad.splitbill.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ariiiahmad.splitbill.domain.Rupiah
import com.ariiiahmad.splitbill.export.SummaryShareText
import com.ariiiahmad.splitbill.export.Sharing
import com.ariiiahmad.splitbill.export.XlsxWriter

/** Total per nama dari tagihan riwayat yang dipilih. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(vm: BillViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val history by vm.history.collectAsStateWithLifecycle()
    val excluded by vm.excluded.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(setOf<String>()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Ringkasan") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") } },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${summary.billCount} dari ${history.size} tagihan dihitung", style = MaterialTheme.typography.bodyMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total semua", fontWeight = FontWeight.Bold)
                            Text(Rupiah.format(summary.grandTotal), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (summary.people.isNotEmpty()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { Sharing.shareToWhatsApp(context, SummaryShareText.build(summary)) }) { Text("Kirim ke WhatsApp") }
                        OutlinedButton(onClick = {
                            runCatching { Sharing.shareSheets(context, "ringkasan", XlsxWriter.sheetsFor(summary)) }
                                .onFailure { vm.showMessage("Gagal membuat file Excel") }
                        }) { Text("Ekspor Excel") }
                    }
                }
            }
            item { Text("Per orang", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            if (summary.people.isEmpty()) {
                item { Text("Tidak ada tagihan yang dipilih.", style = MaterialTheme.typography.bodySmall) }
            }
            items(summary.people, key = { "p" + it.name.lowercase() }) { p ->
                val open = p.name in expanded
                Card(Modifier.fillMaxWidth().clickable { expanded = if (open) expanded - p.name else expanded + p.name }) {
                    Column(Modifier.padding(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text(Rupiah.format(p.total), fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "${p.bills.size} tagihan" + if (open) "" else " (ketuk untuk rincian)",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (open) {
                            p.bills.forEach { Text("${it.billTitle}: ${Rupiah.format(it.amount)}", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Tagihan yang dihitung", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { vm.setAllInSummary(true) }) { Text("Semua") }
                    TextButton(onClick = { vm.setAllInSummary(false) }) { Text("Kosongkan") }
                }
            }
            items(history, key = { "b${it.id}" }) { bill ->
                Row(Modifier.fillMaxWidth().clickable { vm.toggleInSummary(bill.id) }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = bill.id !in excluded, onCheckedChange = { vm.toggleInSummary(bill.id) })
                    Text(bill.title, Modifier.weight(1f))
                    Text(Rupiah.format(bill.total), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
