package com.parkingmanager.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val language: String = "hi",
    @ColumnInfo(name = "voice_enabled")
    val voiceEnabled: Boolean = false,
    @ColumnInfo(name = "default_monthly_fee")
    val defaultMonthlyFee: Long = 500L,
    @ColumnInfo(name = "notification_enabled")
    val notificationEnabled: Boolean = true,
    @ColumnInfo(name = "created_at")
    val createdAt: Instant,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Instant
)

