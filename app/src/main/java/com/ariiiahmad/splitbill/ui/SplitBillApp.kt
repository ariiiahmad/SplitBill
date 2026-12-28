package com.ariiiahmad.splitbill.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ariiiahmad.splitbill.data.BillEntity
import com.ariiiahmad.splitbill.domain.Rupiah
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Screen { HOME, EDITOR, SUMMARY }

@Composable
fun SplitBillApp(vm: BillViewModel = viewModel()) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    val snackbar = remember { SnackbarHostState() }
    val message by vm.message.collectAsStateWithLifecycle()
    LaunchedEffect(message) {
        message?.let {
            snackbar.showSnackbar(it)
            vm.consumeMessage()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (screen) {
                Screen.EDITOR -> {
                    BackHandler { screen = Screen.HOME }
                    EditorScreen(vm, onBack = { screen = Screen.HOME })
                }
                Screen.SUMMARY -> {
                    BackHandler { screen = Screen.HOME }
                    SummaryScreen(vm, onBack = { screen = Screen.HOME })
                }
                Screen.HOME -> HomeScreen(
                    vm,
                    onNew = { vm.newBill(); screen = Screen.EDITOR },
                    onOpen = { vm.open(it); screen = Screen.EDITOR },
                    onSummary = { screen = Screen.SUMMARY },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(vm: BillViewModel, onNew: () -> Unit, onOpen: (BillEntity) -> Unit, onSummary: () -> Unit) {
    val history by vm.history.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<BillEntity?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Split Bill") },
                actions = { if (history.isNotEmpty()) TextButton(onClick = onSummary) { Text("Ringkasan") } },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onNew, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Tagihan Baru") })
        },
    ) { padding ->
        if (history.isEmpty()) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada riwayat tagihan.\nKetuk \"Tagihan Baru\" untuk mulai.", modifier = Modifier.padding(32.dp))
            }
        } else {
            LazyColumn(Modifier.padding(padding), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(history, key = { it.id }) { bill ->
                    Card(Modifier.fillMaxWidth().clickable { onOpen(bill) }) {
                        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(bill.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")).format(Date(bill.createdAt)),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(Rupiah.format(bill.total), style = MaterialTheme.typography.bodyLarge)
                            }
                            IconButton(onClick = { toDelete = bill }) { Icon(Icons.Default.Delete, "Hapus") }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { bill ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Hapus tagihan?") },
            text = { Text("\"${bill.title}\" akan dihapus permanen.") },
            confirmButton = { TextButton(onClick = { vm.delete(bill); toDelete = null }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Batal") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorScreen(vm: BillViewModel, onBack: () -> Unit) {
    val bill by vm.bill.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf("Item", "Orang", "Biaya", "Hasil")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = bill.title,
                        onValueChange = vm::setTitle,
                        placeholder = { Text("Nama tagihan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") } },
                actions = { IconButton(onClick = vm::save) { Icon(Icons.Default.Check, "Simpan") } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { i, label -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) }) }
            }
            when (tab) {
                0 -> ItemsTab(vm)
                1 -> PeopleTab(vm)
                2 -> ChargesTab(vm)
                else -> ResultTab(vm)
            }
        }
    }
}

/** Kolom angka: hanya digit (atau digit dan titik/koma jika [decimal]). */
@Composable
fun NumberField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, decimal: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val ok = if (decimal) raw.all { it.isDigit() || it == '.' } && raw.count { it == '.' } <= 1 else raw.all { it.isDigit() }
            if (ok && raw.length <= 12) onChange(raw)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier,
    )
}
