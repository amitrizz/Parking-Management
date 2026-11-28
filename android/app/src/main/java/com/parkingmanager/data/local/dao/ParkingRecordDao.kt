package com.parkingmanager.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.parkingmanager.data.local.entity.ParkingRecordEntity
import com.parkingmanager.domain.model.ParkingStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ParkingRecordDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: ParkingRecordEntity): Long

    @Update
    suspend fun update(record: ParkingRecordEntity)

    @Query("SELECT * FROM parking_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ParkingRecordEntity?

    @Query("SELECT * FROM parking_records WHERE vehicle_id = :vehicleId AND parking_status IN ('ACTIVE', 'EXPIRED') LIMIT 1")
    suspend fun getCurrentForVehicle(vehicleId: Long): ParkingRecordEntity?

    @Query("SELECT * FROM parking_records WHERE vehicle_id = :vehicleId ORDER BY created_at DESC")
    fun observeHistoryForVehicle(vehicleId: Long): Flow<List<ParkingRecordEntity>>

    @Query("SELECT * FROM parking_records WHERE parking_status IN ('ACTIVE', 'EXPIRED')")
    suspend fun getAllActiveOrGraceRecords(): List<ParkingRecordEntity>

    @Query("SELECT * FROM parking_records WHERE parking_status = :status ORDER BY expiry_date ASC")
    fun observeByStatus(status: ParkingStatus): Flow<List<ParkingRecordEntity>>

    @Query("SELECT COUNT(*) FROM parking_records WHERE parking_status = :status")
    fun observeCountByStatus(status: ParkingStatus): Flow<Int>

    @Query("SELECT * FROM parking_records ORDER BY created_at DESC")
    fun observeAll(): Flow<List<ParkingRecordEntity>>
}

