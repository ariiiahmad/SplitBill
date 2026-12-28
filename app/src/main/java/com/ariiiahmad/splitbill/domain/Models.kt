package com.ariiiahmad.splitbill.domain

import kotlinx.serialization.Serializable

@Serializable
data class Person(val id: Long, val name: String)

/**
 * Satu baris menu di struk. [price] adalah harga satuan dalam Rupiah.
 * [shares] memetakan id orang ke jumlah porsi yang ia tanggung (dipakai pada mode [SplitMode.PER_ITEM]).
 */
@Serializable
data class Item(
    val id: Long,
    val name: String,
    val price: Long,
    val qty: Int = 1,
    val shares: Map<Long, Int> = emptyMap(),
) {
    val total: Long get() = price * qty
}

@Serializable
enum class SplitMode { EQUAL, PER_ITEM }

@Serializable
enum class ChargeType { PERCENT, NOMINAL }

@Serializable
data class Charge(val type: ChargeType = ChargeType.PERCENT, val value: Double = 0.0)

@Serializable
data class Bill(
    val id: Long = 0,
    val title: String = "",
    val mode: SplitMode = SplitMode.EQUAL,
    val people: List<Person> = emptyList(),
    val items: List<Item> = emptyList(),
    val discount: Charge = Charge(),
    val service: Charge = Charge(),
    val tax: Charge = Charge(),
    val createdAt: Long = 0,
)

data class LineShare(val label: String, val amount: Long)

data class PersonResult(
    val person: Person,
    val lines: List<LineShare>,
    val base: Long,
    val discount: Long,
    val service: Long,
    val tax: Long,
) {
    val total: Long get() = base - discount + service + tax
}

data class BillResult(
    val subtotal: Long,
    val discount: Long,
    val service: Long,
    val tax: Long,
    val people: List<PersonResult>,
    /** Item yang belum dibagikan ke siapa pun (hanya pada mode per item). */
    val unassigned: List<Item>,
) {
    val total: Long get() = subtotal - discount + service + tax
}
