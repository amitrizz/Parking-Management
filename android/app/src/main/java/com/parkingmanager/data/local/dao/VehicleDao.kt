package com.parkingmanager.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.parkingmanager.data.local.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(vehicle: VehicleEntity): Long

    @Update
    suspend fun update(vehicle: VehicleEntity)

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VehicleEntity?

    @Query("SELECT * FROM vehicles WHERE vehicle_number = :normalizedNumber LIMIT 1")
    suspend fun getByNumber(normalizedNumber: String): VehicleEntity?

    @Query("SELECT * FROM vehicles ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE vehicle_number LIKE '%' || :query || '%' ORDER BY updated_at DESC")
    fun searchByNumber(query: String): Flow<List<VehicleEntity>>
}

