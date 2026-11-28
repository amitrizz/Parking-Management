package com.parkingmanager.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.parkingmanager.domain.model.VehicleType
import java.time.Instant

@Entity(
    tableName = "vehicles",
    indices = [
        Index(value = ["vehicle_number"], unique = true)
    ]
)
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "vehicle_number")
    val vehicleNumber: String,
    @ColumnInfo(name = "vehicle_type")
    val vehicleType: VehicleType,
    @ColumnInfo(name = "image_path")
    val imagePath: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant
)

