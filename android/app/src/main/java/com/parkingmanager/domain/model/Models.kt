package com.parkingmanager.domain.model

import java.time.Instant
import java.time.LocalDate

data class Vehicle(
    val id: Long = 0,
    val vehicleNumber: String,
    val vehicleType: VehicleType,
    val imagePath: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
)

data class ParkingRecord(
    val id: Long = 0,
    val vehicleId: Long,
    val startDate: LocalDate,
    val expiryDate: LocalDate,
    val graceEndDate: LocalDate,
    val monthlyAmount: Long,
    val parkingStatus: ParkingStatus,
    val paymentStatus: PaymentStatus,
    val renewedFromId: Long? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now()
)

data class Payment(
    val id: Long = 0,
    val parkingId: Long,
    val amount: Long,
    val paymentMethod: PaymentMethod,
    val paymentDate: LocalDate,
    val notes: String? = null,
    val createdAt: Instant = Instant.now()
)

data class ActivityLog(
    val id: Long = 0,
    val vehicleId: Long,
    val parkingId: Long? = null,
    val action: String,
    val description: String,
    val createdAt: Instant = Instant.now()
)

data class AppSettings(
    val language: String = "hi",
    val voiceEnabled: Boolean = false,
    val defaultMonthlyFee: Long = 500L,
    val notificationEnabled: Boolean = true
)

data class VehicleWithCurrentParking(
    val vehicle: Vehicle,
    val currentParking: ParkingRecord?
)

