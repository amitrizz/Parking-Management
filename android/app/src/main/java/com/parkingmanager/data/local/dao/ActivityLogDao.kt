package com.parkingmanager.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.parkingmanager.data.local.entity.ActivityLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityLogDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: ActivityLogEntity): Long

    @Query("SELECT * FROM activity_logs ORDER BY created_at DESC")
    fun observeAll(): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs WHERE vehicle_id = :vehicleId ORDER BY created_at DESC")
    fun observeForVehicle(vehicleId: Long): Flow<List<ActivityLogEntity>>
}

