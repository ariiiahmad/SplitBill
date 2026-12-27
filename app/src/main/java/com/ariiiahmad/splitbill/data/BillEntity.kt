package com.ariiiahmad.splitbill.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Tagihan tersimpan. Isi lengkap tagihan disimpan sebagai JSON di [json]. */
@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val total: Long,
    val createdAt: Long,
    val json: String,
)
