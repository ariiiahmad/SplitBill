package com.ariiiahmad.splitbill.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ariiiahmad.splitbill.domain.Rupiah
import com.ariiiahmad.splitbill.domain.SplitMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleTab(vm: BillViewModel) {
    val bill by vm.bill.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("") }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text("Cara pembagian", style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                SegmentedButton(
                    selected = bill.mode == SplitMode.EQUAL,
                    onClick = { vm.setMode(SplitMode.EQUAL) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("Bagi rata") }
                SegmentedButton(
                    selected = bill.mode == SplitMode.PER_ITEM,
                    onClick = { vm.setMode(SplitMode.PER_ITEM) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text("Per item") }
            }
            Spacer(Modifier.height(16.dp))
            Text("Peserta", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(enabled = name.isNotBlank(), onClick = { vm.addPerson(name); name = "" }) { Text("Tambah") }
            }
        }
        items(bill.people, key = { "p${it.id}" }) { person ->
            ListItem(
                headlineContent = { Text(person.name) },
                trailingContent = { IconButton(onClick = { vm.removePerson(person.id) }) { Icon(Icons.Default.Close, "Hapus ${person.name}") } },
            )
        }

        if (bill.mode == SplitMode.PER_ITEM) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("Siapa membeli apa", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Atur jumlah porsi tiap orang. Item dengan beberapa orang dibagi sesuai porsi.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (bill.items.isEmpty()) Text("Tambahkan item di tab Item terlebih dahulu.", Modifier.padding(top = 8.dp))
                if (bill.people.isEmpty()) Text("Tambahkan peserta terlebih dahulu.", Modifier.padding(top = 8.dp))
            }
            if (bill.people.isNotEmpty()) {
                items(bill.items, key = { "i${it.id}" }) { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${item.name} (${item.qty} x ${Rupiah.format(item.price)})", style = MaterialTheme.typography.titleSmall)
                            bill.people.forEach { person ->
                                val n = item.shares[person.id] ?: 0
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(person.name, Modifier.weight(1f))
                                    OutlinedButton(enabled = n > 0, onClick = { vm.setShare(item.id, person.id, n - 1) }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(36.dp)) { Text("-") }
                                    Text("$n", Modifier.width(36.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                    OutlinedButton(onClick = { vm.setShare(item.id, person.id, n + 1) }, contentPadding = PaddingValues(0.dp), modifier = Modifier.size(36.dp)) { Text("+") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
