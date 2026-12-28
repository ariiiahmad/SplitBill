package com.ariiiahmad.splitbill.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ariiiahmad.splitbill.domain.Charge
import com.ariiiahmad.splitbill.domain.ChargeType

@Composable
fun ChargesTab(vm: BillViewModel) {
    val bill by vm.bill.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "Urutan: diskon dari subtotal, lalu service charge, lalu pajak dari (subtotal - diskon + service). " +
                "Setiap biaya dibagi sesuai porsi belanja tiap orang.",
            style = MaterialTheme.typography.bodySmall,
        )
        ChargeEditor("Diskon", bill.discount) { vm.setCharge(ChargeKind.DISCOUNT, it) }
        ChargeEditor("Service charge", bill.service) { vm.setCharge(ChargeKind.SERVICE, it) }
        ChargeEditor("Pajak", bill.tax) { vm.setCharge(ChargeKind.TAX, it) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChargeEditor(label: String, charge: Charge, onChange: (Charge) -> Unit) {
    var text by remember { mutableStateOf(formatValue(charge.value)) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberField(
                    label = if (charge.type == ChargeType.PERCENT) "Persen (%)" else "Nominal (Rp)",
                    value = text,
                    onChange = {
                        text = it
                        onChange(charge.copy(value = it.toDoubleOrNull() ?: 0.0))
                    },
                    decimal = charge.type == ChargeType.PERCENT,
                    modifier = Modifier.weight(1f),
                )
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = charge.type == ChargeType.PERCENT,
                        onClick = { onChange(charge.copy(type = ChargeType.PERCENT)) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text("%") }
                    SegmentedButton(
                        selected = charge.type == ChargeType.NOMINAL,
                        onClick = {
                            text = text.substringBefore('.')
                            onChange(Charge(ChargeType.NOMINAL, text.toDoubleOrNull() ?: 0.0))
                        },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text("Rp") }
                }
            }
        }
    }
}

private fun formatValue(v: Double): String =
    if (v == 0.0) "" else if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
