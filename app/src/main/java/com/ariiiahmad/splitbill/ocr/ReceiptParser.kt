package com.ariiiahmad.splitbill.ocr

/** Satu baris teks hasil OCR beserta posisinya di gambar. */
data class OcrLine(val text: String, val left: Int, val top: Int, val bottom: Int) {
    val centerY: Double get() = (top + bottom) / 2.0
    val height: Int get() = (bottom - top).coerceAtLeast(1)
}

data class ParsedItem(val name: String, val price: Long, val qty: Int)

/**
 * Mengubah hasil OCR struk menjadi daftar item. Hasilnya heuristik dan perlu dicek pengguna.
 */
object ReceiptParser {

    private val amountRegex = Regex("""\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{1,2})?|\d{4,}""")
    private val qtyRegex = Regex("""^(\d{1,2})\s*[xX]?\s+(?=\p{L})""")
    private val skipWords = listOf(
        "total", "subtotal", "sub total", "sub-total", "pajak", "tax", "ppn", "pb1", "service", "servis",
        "layanan", "diskon", "discount", "disc", "tunai", "cash", "kembali", "kembalian", "change",
        "bayar", "payment", "kartu", "card", "debit", "kredit", "credit", "qris", "rounding", "pembulatan",
        "tgl", "tanggal", "jam", "kasir", "cashier", "meja", "table", "npwp", "telp", "phone", "terima kasih",
    )

    fun parse(lines: List<OcrLine>): List<ParsedItem> = parseRows(toRows(lines))

    /** Menggabungkan potongan teks yang sejajar secara vertikal menjadi satu baris. */
    fun toRows(lines: List<OcrLine>): List<String> {
        val sorted = lines.filter { it.text.isNotBlank() }.sortedBy { it.centerY }
        val rows = mutableListOf<MutableList<OcrLine>>()
        for (line in sorted) {
            val current = rows.lastOrNull()
            if (current != null) {
                val avgY = current.map { it.centerY }.average()
                val avgH = current.map { it.height }.average()
                if (kotlin.math.abs(line.centerY - avgY) <= maxOf(avgH, line.height.toDouble()) * 0.6) {
                    current += line
                    continue
                }
            }
            rows += mutableListOf(line)
        }
        return rows.map { row -> row.sortedBy { it.left }.joinToString(" ") { it.text.trim() } }
    }

    fun parseRows(rows: List<String>): List<ParsedItem> = rows.mapNotNull(::parseRow)

    fun parseRow(raw: String): ParsedItem? {
        val row = raw.trim()
        val lower = row.lowercase()
        if (skipWords.any { Regex("""\b${Regex.escape(it)}\b""").containsMatchIn(lower) }) return null

        val matches = amountRegex.findAll(row).toList()
        if (matches.isEmpty()) return null
        val total = parseAmount(matches.last().value) ?: return null
        if (total <= 0) return null

        var name = row.substring(0, matches.first().range.first)
            .replace(Regex("""(?i)rp\.?\s*$"""), "")
        var qty = 1
        qtyRegex.find(name)?.let {
            qty = it.groupValues[1].toInt().coerceAtLeast(1)
            name = name.substring(it.range.last + 1)
        }
        name = name.trim().trimEnd('x', 'X', '@', '*', '-', ':').trim()
        if (name.none { it.isLetter() }) return null

        return if (qty > 1 && total % qty == 0L) {
            ParsedItem(name, total / qty, qty)
        } else {
            ParsedItem(name, total, 1)
        }
    }

    /** "25.000" -> 25000, "25,000.00" -> 25000, "25.000,00" -> 25000. */
    fun parseAmount(text: String): Long? {
        var s = text.trim().replace(Regex("""(?i)^rp\.?\s*"""), "")
        s = s.replace(Regex("""[.,]\d{1,2}$"""), "")
        s = s.replace(".", "").replace(",", "")
        return s.toLongOrNull()
    }
}
