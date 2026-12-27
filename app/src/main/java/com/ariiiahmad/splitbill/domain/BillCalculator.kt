package com.ariiiahmad.splitbill.domain

import kotlin.math.roundToLong

object BillCalculator {

    /**
     * Urutan perhitungan:
     * 1. diskon dari subtotal,
     * 2. service charge dari (subtotal - diskon),
     * 3. pajak dari (subtotal - diskon + service).
     * Tiap komponen dibagi ke orang secara proporsional terhadap subtotal masing-masing,
     * dengan metode sisa terbesar sehingga jumlah semua orang selalu sama dengan total tagihan.
     */
    fun calculate(bill: Bill): BillResult {
        val people = bill.people
        if (people.isEmpty()) {
            val subtotal = if (bill.mode == SplitMode.EQUAL) bill.items.sumOf { it.total } else 0L
            return BillResult(subtotal, 0, 0, 0, emptyList(), unassigned(bill))
        }

        val bases = LongArray(people.size)
        val lines = List(people.size) { mutableListOf<LineShare>() }

        when (bill.mode) {
            SplitMode.EQUAL -> {
                val subtotal = bill.items.sumOf { it.total }
                val parts = allocate(subtotal, List(people.size) { 1L })
                parts.forEachIndexed { i, amount ->
                    bases[i] = amount
                    lines[i] += LineShare("Bagi rata", amount)
                }
            }
            SplitMode.PER_ITEM -> {
                for (item in bill.items) {
                    val weights = people.map { (item.shares[it.id] ?: 0).coerceAtLeast(0).toLong() }
                    if (weights.sum() == 0L) continue
                    allocate(item.total, weights).forEachIndexed { i, amount ->
                        if (weights[i] > 0) {
                            bases[i] += amount
                            lines[i] += LineShare(item.name, amount)
                        }
                    }
                }
            }
        }

        val subtotal = bases.sum()
        val discount = minOf(amountOf(bill.discount, subtotal), subtotal)
        val afterDiscount = subtotal - discount
        val service = amountOf(bill.service, afterDiscount)
        val tax = amountOf(bill.tax, afterDiscount + service)

        val weights = bases.toList()
        val discountParts = allocate(discount, weights)
        val serviceParts = allocate(service, weights)
        val taxParts = allocate(tax, weights)

        val results = people.mapIndexed { i, person ->
            PersonResult(person, lines[i], bases[i], discountParts[i], serviceParts[i], taxParts[i])
        }
        return BillResult(subtotal, discount, service, tax, results, unassigned(bill))
    }

    private fun unassigned(bill: Bill): List<Item> {
        if (bill.mode != SplitMode.PER_ITEM) return emptyList()
        val ids = bill.people.map { it.id }.toSet()
        return bill.items.filter { item -> item.shares.none { (id, n) -> id in ids && n > 0 } }
    }

    private fun amountOf(charge: Charge, base: Long): Long {
        val v = charge.value.coerceAtLeast(0.0)
        return when (charge.type) {
            ChargeType.PERCENT -> (base * v / 100.0).roundToLong()
            ChargeType.NOMINAL -> v.roundToLong()
        }
    }

    /**
     * Membagi [total] sesuai [weights] dalam bilangan bulat (metode sisa terbesar).
     * Jika semua bobot nol, dibagi rata. Hasil selalu berjumlah tepat [total].
     */
    fun allocate(total: Long, weights: List<Long>): List<Long> {
        if (weights.isEmpty()) return emptyList()
        val w = if (weights.sum() == 0L) List(weights.size) { 1L } else weights
        val sum = w.sum()
        val result = LongArray(w.size) { total * w[it] / sum }
        var left = total - result.sum()
        val order = w.indices.sortedWith(
            compareByDescending<Int> { total * w[it] % sum }.thenBy { it },
        )
        var k = 0
        while (left > 0) {
            val idx = order[k % order.size]
            result[idx] = result[idx] + 1L
            left--
            k++
        }
        return result.toList()
    }
}
