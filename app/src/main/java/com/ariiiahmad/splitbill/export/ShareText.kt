package com.ariiiahmad.splitbill.export

import com.ariiiahmad.splitbill.domain.Bill
import com.ariiiahmad.splitbill.domain.BillResult
import com.ariiiahmad.splitbill.domain.Rupiah

/** Ringkasan teks untuk dikirim lewat WhatsApp. */
object ShareText {
    fun build(bill: Bill, result: BillResult): String = buildString {
        val title = bill.title.ifBlank { "Tagihan" }
        appendLine("*Split Bill: $title*")
        appendLine("Subtotal: ${Rupiah.format(result.subtotal)}")
        if (result.discount > 0) appendLine("Diskon: -${Rupiah.format(result.discount)}")
        if (result.service > 0) appendLine("Service charge: ${Rupiah.format(result.service)}")
        if (result.tax > 0) appendLine("Pajak: ${Rupiah.format(result.tax)}")
        appendLine("*Total: ${Rupiah.format(result.total)}*")
        appendLine()
        result.people.forEach { p ->
            appendLine("*${p.person.name}*: ${Rupiah.format(p.total)}")
            p.lines.forEach { appendLine("  - ${it.label}: ${Rupiah.format(it.amount)}") }
            val extras = buildList {
                if (p.discount > 0) add("diskon -${Rupiah.format(p.discount)}")
                if (p.service > 0) add("service ${Rupiah.format(p.service)}")
                if (p.tax > 0) add("pajak ${Rupiah.format(p.tax)}")
            }
            if (extras.isNotEmpty()) appendLine("  (${extras.joinToString(", ")})")
        }
    }.trimEnd()
}

object SummaryShareText {
    fun build(summary: com.ariiiahmad.splitbill.domain.HistorySummaryResult): String = buildString {
        appendLine("*Ringkasan Split Bill (${summary.billCount} tagihan)*")
        appendLine()
        summary.people.forEach { p ->
            appendLine("*${p.name}*: ${Rupiah.format(p.total)}")
            p.bills.forEach { appendLine("  - ${it.billTitle}: ${Rupiah.format(it.amount)}") }
        }
        appendLine()
        append("*Total semua: ${Rupiah.format(summary.grandTotal)}*")
    }
}
