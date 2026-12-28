package com.ariiiahmad.splitbill

import com.ariiiahmad.splitbill.domain.*
import org.junit.Assert.assertEquals
import org.junit.Test

class HistorySummaryTest {
    @Test
    fun sumsPerNameAcrossBills_caseAndSpaceInsensitive() {
        val bill1 = Bill(
            title = "Makan Siang",
            people = listOf(Person(1, "Andi"), Person(2, "Budi")),
            items = listOf(Item(1, "Nasi", 20_000, 2)),
        )
        val bill2 = Bill(
            title = "Ngopi",
            mode = SplitMode.PER_ITEM,
            people = listOf(Person(10, " andi "), Person(11, "Cici")),
            items = listOf(
                Item(1, "Kopi", 30_000, 1, mapOf(10L to 1)),
                Item(2, "Teh", 10_000, 1, mapOf(11L to 1)),
            ),
            tax = Charge(ChargeType.PERCENT, 10.0),
        )
        val r = HistorySummary.summarize(listOf(bill1, bill2))

        assertEquals(listOf("Andi", "Budi", "Cici"), r.people.map { it.name })
        val andi = r.people.first()
        assertEquals(20_000L + 33_000L, andi.total)
        assertEquals(listOf(BillShare("Makan Siang", 20_000), BillShare("Ngopi", 33_000)), andi.bills)
        assertEquals(40_000L + 44_000L, r.grandTotal)
        assertEquals(2, r.billCount)
    }

    @Test
    fun emptyInput() {
        assertEquals(0, HistorySummary.summarize(emptyList()).people.size)
    }
}
