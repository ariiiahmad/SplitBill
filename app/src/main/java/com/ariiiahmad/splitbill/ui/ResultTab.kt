package com.ariiiahmad.splitbill.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ariiiahmad.splitbill.domain.Rupiah
import com.ariiiahmad.splitbill.export.ShareText
import com.ariiiahmad.splitbill.export.Sharing

@Composable
fun ResultTab(vm: BillViewModel) {
    val context = LocalContext.current
    val bill by vm.bill.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()

    if (bill.people.isEmpty() || bill.items.isEmpty()) {
        Box(Modifier.fillMaxSize()) {
            Text("Tambahkan item dan peserta untuk melihat hasil.", Modifier.padding(32.dp))
        }
        return
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (result.unassigned.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        "Belum dibagikan ke siapa pun (tidak dihitung): " + result.unassigned.joinToString { it.name },
                        Modifier.padding(12.dp),
                    )
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    SummaryRow("Subtotal", Rupiah.format(result.subtotal))
                    if (result.discount > 0) SummaryRow("Diskon", "-" + Rupiah.format(result.discount))
                    if (result.service > 0) SummaryRow("Service charge", Rupiah.format(result.service))
                    if (result.tax > 0) SummaryRow("Pajak", Rupiah.format(result.tax))
                    HorizontalDivider(Modifier.padding(vertical = 4.dp))
                    SummaryRow("Total", Rupiah.format(result.total), bold = true)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { Sharing.shareToWhatsApp(context, ShareText.build(bill, result)) }) { Text("Kirim ke WhatsApp") }
                OutlinedButton(onClick = {
                    runCatching { Sharing.shareExcel(context, bill.title, result) }
                        .onFailure { vm.showMessage("Gagal membuat file Excel") }
                }) { Text("Ekspor Excel") }
            }
        }
        items(result.people, key = { it.person.id }) { p ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    SummaryRow(p.person.name, Rupiah.format(p.total), bold = true)
                    p.lines.forEach { Text("${it.label}: ${Rupiah.format(it.amount)}", style = MaterialTheme.typography.bodySmall) }
                    if (p.discount > 0) Text("Diskon: -${Rupiah.format(p.discount)}", style = MaterialTheme.typography.bodySmall)
                    if (p.service > 0) Text("Service: ${Rupiah.format(p.service)}", style = MaterialTheme.typography.bodySmall)
                    if (p.tax > 0) Text("Pajak: ${Rupiah.format(p.tax)}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    val weight = if (bold) FontWeight.Bold else FontWeight.Normal
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = weight)
        Text(value, fontWeight = weight)
    }
}
