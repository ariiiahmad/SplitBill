package com.ariiiahmad.splitbill

import com.ariiiahmad.splitbill.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BillCalculatorTest {
    private val a = Person(1, "Andi")
    private val b = Person(2, "Budi")
    private val c = Person(3, "Cici")

    @Test
    fun allocate_sumsExactlyAndFollowsWeights() {
        val r = BillCalculator.allocate(100, listOf(1, 1, 1))
        assertEquals(100L, r.sum())
        assertEquals(listOf(34L, 33L, 33L), r)
        assertEquals(listOf(0L, 0L), BillCalculator.allocate(0, listOf(0, 0)))
        assertEquals(listOf(5L, 5L), BillCalculator.allocate(10, listOf(0, 0)))
    }

    @Test
    fun equalSplit_noCharges() {
        val bill = Bill(
            people = listOf(a, b, c),
            items = listOf(Item(1, "Nasi", 10_000, 2), Item(2, "Teh", 5_000, 2)),
        )
        val r = BillCalculator.calculate(bill)
        assertEquals(30_000L, r.subtotal)
        assertEquals(listOf(10_000L, 10_000L, 10_000L), r.people.map { it.total })
    }

    @Test
    fun perItem_sharedItemAndCharges() {
        val bill = Bill(
            mode = SplitMode.PER_ITEM,
            people = listOf(a, b),
            items = listOf(
                Item(1, "Nasi Goreng", 30_000, 1, mapOf(1L to 1)),
                Item(2, "Pizza", 60_000, 1, mapOf(1L to 1, 2L to 1)),
                Item(3, "Es Teh", 10_000, 2, mapOf(2L to 2)),
            ),
            discount = Charge(ChargeType.NOMINAL, 10_000.0),
            service = Charge(ChargeType.PERCENT, 5.0),
            tax = Charge(ChargeType.PERCENT, 10.0),
        )
        val r = BillCalculator.calculate(bill)
        // Andi: 30.000 + 30.000 = 60.000, Budi: 30.000 + 20.000 = 50.000
        assertEquals(listOf(60_000L, 50_000L), r.people.map { it.base })
        assertEquals(110_000L, r.subtotal)
        assertEquals(10_000L, r.discount)
        assertEquals(5_000L, r.service)            // 5% x 100.000
        assertEquals(10_500L, r.tax)               // 10% x 105.000
        assertEquals(115_500L, r.total)
        assertEquals(r.total, r.people.sumOf { it.total })
        assertTrue(r.unassigned.isEmpty())
    }

    @Test
    fun perItem_unassignedItemsAreReportedAndExcluded() {
        val bill = Bill(
            mode = SplitMode.PER_ITEM,
            people = listOf(a),
            items = listOf(Item(1, "Nasi", 10_000, 1, mapOf(1L to 1)), Item(2, "Teh", 5_000)),
        )
        val r = BillCalculator.calculate(bill)
        assertEquals(10_000L, r.subtotal)
        assertEquals(listOf("Teh"), r.unassigned.map { it.name })
    }

    @Test
    fun sharesOfRemovedPeopleAreIgnored() {
        val bill = Bill(
            mode = SplitMode.PER_ITEM,
            people = listOf(a),
            items = listOf(Item(1, "Nasi", 10_000, 1, mapOf(1L to 1, 99L to 1))),
        )
        assertEquals(10_000L, BillCalculator.calculate(bill).people.single().total)
    }

    @Test
    fun discountIsCappedAtSubtotal() {
        val bill = Bill(
            people = listOf(a),
            items = listOf(Item(1, "Nasi", 10_000)),
            discount = Charge(ChargeType.NOMINAL, 50_000.0),
        )
        assertEquals(0L, BillCalculator.calculate(bill).total)
    }

    @Test
    fun totalAlwaysEqualsSumOfPeople_withAwkwardNumbers() {
        val bill = Bill(
            people = listOf(a, b, c),
            items = listOf(Item(1, "X", 33_333, 3), Item(2, "Y", 7_777)),
            discount = Charge(ChargeType.PERCENT, 12.5),
            service = Charge(ChargeType.PERCENT, 7.0),
            tax = Charge(ChargeType.PERCENT, 11.0),
        )
        val r = BillCalculator.calculate(bill)
        assertEquals(r.total, r.people.sumOf { it.total })
    }

    @Test
    fun noPeople_doesNotCrash() {
        val r = BillCalculator.calculate(Bill(items = listOf(Item(1, "X", 1000))))
        assertTrue(r.people.isEmpty())
    }

    @Test
    fun rupiahFormat() {
        assertEquals("Rp0", Rupiah.format(0))
        assertEquals("Rp1.234.567", Rupiah.format(1_234_567))
        assertEquals("-Rp5.000", Rupiah.format(-5_000))
    }
}
