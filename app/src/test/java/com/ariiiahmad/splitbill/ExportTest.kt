package com.ariiiahmad.splitbill

import com.ariiiahmad.splitbill.domain.*
import com.ariiiahmad.splitbill.export.ShareText
import com.ariiiahmad.splitbill.export.Sheet
import com.ariiiahmad.splitbill.export.XlsxWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportTest {
    private val bill = Bill(
        title = "Makan <Malam> & Kopi",
        people = listOf(Person(1, "Andi"), Person(2, "Budi")),
        items = listOf(Item(1, "Nasi", 20_000, 2)),
        tax = Charge(ChargeType.PERCENT, 10.0),
    )
    private val result = BillCalculator.calculate(bill)

    @Test
    fun shareText_containsTotalsAndPeople() {
        val text = ShareText.build(bill, result)
        assertTrue(text.contains("*Total: Rp44.000*"))
        assertTrue(text.contains("*Andi*: Rp22.000"))
        assertTrue(text.contains("Pajak: Rp4.000"))
    }

    @Test
    fun xlsx_isValidZipWithExpectedParts() {
        val out = ByteArrayOutputStream()
        XlsxWriter.write(XlsxWriter.sheetsFor(result) + Sheet("A&B", listOf(listOf("x<y", 5))), out)
        val names = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            generateSequence { zip.nextEntry }.forEach { names[it.name] = zip.readBytes().toString(Charsets.UTF_8) }
        }
        assertTrue(names.keys.containsAll(listOf("[Content_Types].xml", "xl/workbook.xml", "xl/worksheets/sheet1.xml", "xl/worksheets/sheet3.xml")))
        assertTrue(names.getValue("xl/worksheets/sheet1.xml").contains("<v>44000</v>"))
        assertTrue(names.getValue("xl/workbook.xml").contains("A&amp;B"))
        assertTrue(names.getValue("xl/worksheets/sheet3.xml").contains("x&lt;y"))
        assertEquals(7, names.size)
    }
}
