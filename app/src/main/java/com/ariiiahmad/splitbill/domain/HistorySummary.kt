package com.ariiiahmad.splitbill.domain

data class BillShare(val billTitle: String, val amount: Long)

data class PersonSummary(val name: String, val total: Long, val bills: List<BillShare>)

data class HistorySummaryResult(val people: List<PersonSummary>, val billCount: Int) {
    val grandTotal: Long get() = people.sumOf { it.total }
}

/**
 * Menjumlahkan tagihan per nama dari beberapa tagihan tersimpan.
 * Nama dicocokkan tanpa membedakan huruf besar/kecil dan spasi berlebih;
 * nama yang ditampilkan adalah ejaan pertama yang ditemukan.
 */
object HistorySummary {
    fun summarize(bills: List<Bill>): HistorySummaryResult {
        val byKey = linkedMapOf<String, Pair<String, MutableList<BillShare>>>()
        for (bill in bills) {
            val result = BillCalculator.calculate(bill)
            for (p in result.people) {
                val display = normalizeSpaces(p.person.name)
                if (display.isEmpty()) continue
                val entry = byKey.getOrPut(display.lowercase()) { display to mutableListOf() }
                entry.second += BillShare(bill.title.ifBlank { "Tagihan" }, p.total)
            }
        }
        val people = byKey.values
            .map { (name, shares) -> PersonSummary(name, shares.sumOf { it.amount }, shares) }
            .sortedWith(compareByDescending<PersonSummary> { it.total }.thenBy { it.name.lowercase() })
        return HistorySummaryResult(people, bills.size)
    }

    private fun normalizeSpaces(s: String) = s.trim().replace(Regex("\\s+"), " ")
}
