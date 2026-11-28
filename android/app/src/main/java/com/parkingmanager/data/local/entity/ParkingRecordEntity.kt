package com.parkingmanager.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.PaymentStatus
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "parking_records",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ParkingRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["renewed_from_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["vehicle_id"]),
        Index(value = ["parking_status"]),
        Index(value = ["expiry_date"]),
        Index(value = ["renewed_from_id"])
    ]
)
data class ParkingRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: Long,
    @ColumnInfo(name = "start_date")
    val startDate: LocalDate,
    @ColumnInfo(name = "expiry_date")
    val expiryDate: LocalDate,
    @ColumnInfo(name = "grace_end_date")
    val graceEndDate: LocalDate,
    @ColumnInfo(name = "monthly_amount")
    val monthlyAmount: Long,
    @ColumnInfo(name = "parking_status")
    val parkingStatus: ParkingStatus,
    @ColumnInfo(name = "payment_status")
    val paymentStatus: PaymentStatus,
    @ColumnInfo(name = "renewed_from_id")
    val renewedFromId: Long? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant
)

