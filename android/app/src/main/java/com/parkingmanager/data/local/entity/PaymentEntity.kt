package com.parkingmanager.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.parkingmanager.domain.model.PaymentMethod
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = ParkingRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["parking_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["parking_id"])
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "parking_id")
    val parkingId: Long,
    val amount: Long,
    @ColumnInfo(name = "payment_method")
    val paymentMethod: PaymentMethod,
    @ColumnInfo(name = "payment_date")
    val paymentDate: LocalDate,
    val notes: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant
)

