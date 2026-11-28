package com.parkingmanager.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.parkingmanager.data.local.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: PaymentEntity): Long

    @Query("SELECT * FROM payments WHERE parking_id = :parkingId ORDER BY payment_date DESC, created_at DESC")
    fun observeForParking(parkingId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY payment_date DESC, created_at DESC")
    fun observeAll(): Flow<List<PaymentEntity>>
}

