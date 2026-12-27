package com.ariiiahmad.splitbill.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BillEntity>>

    @Upsert
    suspend fun upsert(entity: BillEntity): Long

    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun delete(id: Long)
}
