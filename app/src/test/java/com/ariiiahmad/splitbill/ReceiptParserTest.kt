package com.ariiiahmad.splitbill

import com.ariiiahmad.splitbill.ocr.OcrLine
import com.ariiiahmad.splitbill.ocr.ParsedItem
import com.ariiiahmad.splitbill.ocr.ReceiptParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReceiptParserTest {
    @Test
    fun parseAmount_variants() {
        assertEquals(25_000L, ReceiptParser.parseAmount("25.000"))
        assertEquals(25_000L, ReceiptParser.parseAmount("25,000"))
        assertEquals(25_000L, ReceiptParser.parseAmount("25.000,00"))
        assertEquals(1_250_000L, ReceiptParser.parseAmount("Rp1.250.000"))
        assertEquals(15_000L, ReceiptParser.parseAmount("15000"))
    }

    @Test
    fun parseRow_simpleAndQuantity() {
        assertEquals(ParsedItem("Nasi Goreng", 25_000, 1), ReceiptParser.parseRow("Nasi Goreng 25.000"))
        assertEquals(ParsedItem("Es Teh", 5_000, 2), ReceiptParser.parseRow("2 Es Teh 10.000"))
        assertEquals(ParsedItem("Ayam Bakar", 30_000, 3), ReceiptParser.parseRow("3x Ayam Bakar 30.000 90.000"))
        assertEquals(ParsedItem("Kopi", 18_000, 1), ReceiptParser.parseRow("Kopi Rp 18.000"))
    }

    @Test
    fun parseRow_skipsSummaryAndNoise() {
        assertNull(ReceiptParser.parseRow("Subtotal 100.000"))
        assertNull(ReceiptParser.parseRow("PPN 10% 10.000"))
        assertNull(ReceiptParser.parseRow("Total 110.000"))
        assertNull(ReceiptParser.parseRow("Tunai 150.000"))
        assertNull(ReceiptParser.parseRow("Jl. Merdeka No 5"))
        assertNull(ReceiptParser.parseRow("12.000"))
    }

    @Test
    fun toRows_mergesNameAndPriceOnSameVisualRow() {
        val lines = listOf(
            OcrLine("25.000", 600, 100, 130),
            OcrLine("Nasi Goreng", 20, 102, 132),
            OcrLine("Es Teh", 20, 160, 190),
            OcrLine("5.000", 600, 158, 188),
        )
        val items = ReceiptParser.parse(lines)
        assertEquals(listOf(ParsedItem("Nasi Goreng", 25_000, 1), ParsedItem("Es Teh", 5_000, 1)), items)
    }
}
