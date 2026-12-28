package com.ariiiahmad.splitbill.export

import com.ariiiahmad.splitbill.domain.BillResult
import com.ariiiahmad.splitbill.domain.HistorySummaryResult
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class Sheet(val name: String, val rows: List<List<Any>>)

/**
 * Penulis .xlsx minimal tanpa dependensi (teks sebagai inline string, angka sebagai numerik).
 * Mendukung hingga 26 kolom per sheet.
 */
object XlsxWriter {

    fun write(sheets: List<Sheet>, out: OutputStream) {
        require(sheets.isNotEmpty())
        ZipOutputStream(out).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            val header = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>"""

            entry(
                "[Content_Types].xml",
                header + """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""" +
                    """<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""" +
                    """<Default Extension="xml" ContentType="application/xml"/>""" +
                    """<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
                    sheets.indices.joinToString("") {
                        """<Override PartName="/xl/worksheets/sheet${it + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
                    } + "</Types>",
            )
            entry(
                "_rels/.rels",
                header + """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
            )
            entry(
                "xl/workbook.xml",
                header + """<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""" +
                    sheets.mapIndexed { i, s ->
                        """<sheet name="${escape(s.name.take(31))}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
                    }.joinToString("") + "</sheets></workbook>",
            )
            entry(
                "xl/_rels/workbook.xml.rels",
                header + """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
                    sheets.indices.joinToString("") {
                        """<Relationship Id="rId${it + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${it + 1}.xml"/>"""
                    } + "</Relationships>",
            )
            sheets.forEachIndexed { i, sheet -> entry("xl/worksheets/sheet${i + 1}.xml", sheetXml(sheet, header)) }
        }
    }

    private fun sheetXml(sheet: Sheet, header: String): String = buildString {
        append(header)
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        sheet.rows.forEachIndexed { r, row ->
            require(row.size <= 26) { "Maksimal 26 kolom" }
            append("""<row r="${r + 1}">""")
            row.forEachIndexed { c, value ->
                val ref = "${'A' + c}${r + 1}"
                when (value) {
                    is Number -> append("""<c r="$ref"><v>$value</v></c>""")
                    else -> append("""<c r="$ref" t="inlineStr"><is><t xml:space="preserve">${escape(value.toString())}</t></is></c>""")
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun escape(s: String): String = buildString {
        for (ch in s) {
            when {
                ch == '&' -> append("&amp;")
                ch == '<' -> append("&lt;")
                ch == '>' -> append("&gt;")
                ch == '"' -> append("&quot;")
                ch == '\'' -> append("&apos;")
                ch.code < 0x20 && ch != '\n' && ch != '\t' && ch != '\r' -> Unit // tidak valid di XML 1.0
                else -> append(ch)
            }
        }
    }

    /** Sheet "Ringkasan" (total per orang) dan "Rincian" (menu per orang). */
    fun sheetsFor(result: BillResult): List<Sheet> {
        val summary = mutableListOf<List<Any>>(
            listOf("Nama", "Subtotal", "Diskon", "Service", "Pajak", "Total"),
        )
        result.people.forEach {
            summary += listOf(it.person.name, it.base, it.discount, it.service, it.tax, it.total)
        }
        summary += listOf("TOTAL", result.subtotal, result.discount, result.service, result.tax, result.total)

        val detail = mutableListOf<List<Any>>(listOf("Nama", "Menu", "Jumlah"))
        result.people.forEach { p -> p.lines.forEach { detail += listOf(p.person.name, it.label, it.amount) } }
        return listOf(Sheet("Ringkasan", summary), Sheet("Rincian", detail))
    }

    /** Sheet "Ringkasan" (total per nama) dan "Rincian" (per nama per tagihan) untuk riwayat. */
    fun sheetsFor(summary: HistorySummaryResult): List<Sheet> {
        val totals = mutableListOf<List<Any>>(listOf("Nama", "Jumlah Tagihan", "Total"))
        summary.people.forEach { totals += listOf(it.name, it.bills.size, it.total) }
        totals += listOf("TOTAL", summary.billCount, summary.grandTotal)

        val detail = mutableListOf<List<Any>>(listOf("Nama", "Tagihan", "Jumlah"))
        summary.people.forEach { p -> p.bills.forEach { detail += listOf(p.name, it.billTitle, it.amount) } }
        return listOf(Sheet("Ringkasan", totals), Sheet("Rincian", detail))
    }
}
