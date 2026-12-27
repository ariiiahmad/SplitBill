package com.ariiiahmad.splitbill.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ariiiahmad.splitbill.data.AppDatabase
import com.ariiiahmad.splitbill.data.BillEntity
import com.ariiiahmad.splitbill.domain.*
import com.ariiiahmad.splitbill.ocr.ReceiptScanner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class ChargeKind { DISCOUNT, SERVICE, TAX }

class BillViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).billDao()
    private val json = Json { ignoreUnknownKeys = true }
    private val idGen = AtomicLong(System.currentTimeMillis())
    private fun newId() = idGen.incrementAndGet()

    private val _bill = MutableStateFlow(Bill())
    val bill: StateFlow<Bill> = _bill.asStateFlow()
    val result: StateFlow<BillResult> = _bill
        .map { BillCalculator.calculate(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BillCalculator.calculate(Bill()))

    val history: StateFlow<List<BillEntity>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Tagihan riwayat yang dikeluarkan dari ringkasan (default: semua ikut). */
    private val _excluded = MutableStateFlow<Set<Long>>(emptySet())
    val excluded: StateFlow<Set<Long>> = _excluded.asStateFlow()

    fun toggleInSummary(id: Long) {
        _excluded.value = if (id in _excluded.value) _excluded.value - id else _excluded.value + id
    }

    fun setAllInSummary(include: Boolean) {
        _excluded.value = if (include) emptySet() else history.value.map { it.id }.toSet()
    }

    val summary: StateFlow<HistorySummaryResult> = combine(history, _excluded) { list, excluded ->
        HistorySummary.summarize(
            list.filter { it.id !in excluded }
                .mapNotNull { e -> runCatching { json.decodeFromString<Bill>(e.json) }.getOrNull() },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, HistorySummaryResult(emptyList(), 0))

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun consumeMessage() { _message.value = null }
    fun showMessage(text: String) { _message.value = text }

    private inline fun edit(block: Bill.() -> Bill) { _bill.value = _bill.value.block() }

    // --- tagihan ---
    fun newBill() { _bill.value = Bill() }

    fun open(entity: BillEntity) {
        runCatching { json.decodeFromString<Bill>(entity.json) }
            .onSuccess { _bill.value = it.copy(id = entity.id) }
            .onFailure { showMessage("Tagihan tidak bisa dibuka") }
    }

    fun delete(entity: BillEntity) {
        viewModelScope.launch {
            dao.delete(entity.id)
            if (_bill.value.id == entity.id) newBill()
        }
    }

    fun save() {
        viewModelScope.launch {
            val current = _bill.value
            val now = if (current.createdAt == 0L) System.currentTimeMillis() else current.createdAt
            val title = current.title.ifBlank {
                "Tagihan " + SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")).format(Date(now))
            }
            val toSave = current.copy(title = title, createdAt = now)
            val total = BillCalculator.calculate(toSave).total
            val id = dao.upsert(BillEntity(toSave.id, title, total, now, json.encodeToString(toSave.copy(id = 0))))
            _bill.value = toSave.copy(id = if (toSave.id == 0L) id else toSave.id)
            showMessage("Tagihan disimpan")
        }
    }

    fun setTitle(title: String) = edit { copy(title = title) }
    fun setMode(mode: SplitMode) = edit { copy(mode = mode) }

    // --- orang ---
    fun addPerson(name: String) {
        val n = name.trim()
        if (n.isNotEmpty()) edit { copy(people = people + Person(newId(), n)) }
    }

    fun removePerson(id: Long) = edit {
        copy(
            people = people.filterNot { it.id == id },
            items = items.map { it.copy(shares = it.shares - id) },
        )
    }

    // --- item ---
    fun saveItem(id: Long?, name: String, price: Long, qty: Int) = edit {
        if (id == null) {
            copy(items = items + Item(newId(), name.trim(), price, qty))
        } else {
            copy(items = items.map { if (it.id == id) it.copy(name = name.trim(), price = price, qty = qty) else it })
        }
    }

    fun removeItem(id: Long) = edit { copy(items = items.filterNot { it.id == id }) }

    fun setShare(itemId: Long, personId: Long, shares: Int) = edit {
        copy(
            items = items.map {
                if (it.id != itemId) it
                else it.copy(shares = if (shares <= 0) it.shares - personId else it.shares + (personId to shares))
            },
        )
    }

    // --- biaya ---
    fun setCharge(kind: ChargeKind, charge: Charge) = edit {
        when (kind) {
            ChargeKind.DISCOUNT -> copy(discount = charge)
            ChargeKind.SERVICE -> copy(service = charge)
            ChargeKind.TAX -> copy(tax = charge)
        }
    }

    // --- OCR ---
    fun scan(uri: Uri) {
        viewModelScope.launch {
            _scanning.value = true
            try {
                val parsed = ReceiptScanner.scan(getApplication(), uri)
                if (parsed.isEmpty()) {
                    showMessage("Tidak ada item terbaca. Coba foto lebih jelas atau input manual.")
                } else {
                    edit { copy(items = items + parsed.map { Item(newId(), it.name, it.price, it.qty) }) }
                    showMessage("${parsed.size} item terbaca. Periksa kembali hasilnya.")
                }
            } catch (e: Exception) {
                showMessage("Gagal membaca struk: ${e.message ?: "kesalahan tidak diketahui"}")
            } finally {
                _scanning.value = false
            }
        }
    }
}
