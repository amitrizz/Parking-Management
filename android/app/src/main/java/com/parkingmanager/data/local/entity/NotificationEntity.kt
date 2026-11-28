package com.parkingmanager.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.parkingmanager.domain.model.NotificationType
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "notifications",
    foreignKeys = [
        ForeignKey(
            entity = ParkingRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["parking_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["parking_id", "notification_type"], unique = true)
    ]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "parking_id")
    val parkingId: Long,
    @ColumnInfo(name = "notification_type")
    val notificationType: NotificationType,
    @ColumnInfo(name = "scheduled_date")
    val scheduledDate: LocalDate,
    @ColumnInfo(name = "sent_at")
    val sentAt: Instant? = null,
    @ColumnInfo(name = "is_sent")
    val isSent: Boolean = false
)

