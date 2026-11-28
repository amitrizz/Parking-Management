package com.parkingmanager.data.local.mapper

import com.parkingmanager.data.local.entity.ActivityLogEntity
import com.parkingmanager.data.local.entity.AppSettingsEntity
import com.parkingmanager.data.local.entity.ParkingRecordEntity
import com.parkingmanager.data.local.entity.PaymentEntity
import com.parkingmanager.data.local.entity.VehicleEntity
import com.parkingmanager.domain.model.ActivityLog
import com.parkingmanager.domain.model.AppSettings
import com.parkingmanager.domain.model.ParkingRecord
import com.parkingmanager.domain.model.Payment
import com.parkingmanager.domain.model.Vehicle

fun VehicleEntity.toDomain() = Vehicle(
    id = id,
    vehicleNumber = vehicleNumber,
    vehicleType = vehicleType,
    imagePath = imagePath,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Vehicle.toEntity() = VehicleEntity(
    id = id,
    vehicleNumber = vehicleNumber,
    vehicleType = vehicleType,
    imagePath = imagePath,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ParkingRecordEntity.toDomain() = ParkingRecord(
    id = id,
    vehicleId = vehicleId,
    startDate = startDate,
    expiryDate = expiryDate,
    graceEndDate = graceEndDate,
    monthlyAmount = monthlyAmount,
    parkingStatus = parkingStatus,
    paymentStatus = paymentStatus,
    renewedFromId = renewedFromId,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun ParkingRecord.toEntity() = ParkingRecordEntity(
    id = id,
    vehicleId = vehicleId,
    startDate = startDate,
    expiryDate = expiryDate,
    graceEndDate = graceEndDate,
    monthlyAmount = monthlyAmount,
    parkingStatus = parkingStatus,
    paymentStatus = paymentStatus,
    renewedFromId = renewedFromId,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PaymentEntity.toDomain() = Payment(
    id = id,
    parkingId = parkingId,
    amount = amount,
    paymentMethod = paymentMethod,
    paymentDate = paymentDate,
    notes = notes,
    createdAt = createdAt
)

fun Payment.toEntity() = PaymentEntity(
    id = id,
    parkingId = parkingId,
    amount = amount,
    paymentMethod = paymentMethod,
    paymentDate = paymentDate,
    notes = notes,
    createdAt = createdAt
)

fun ActivityLogEntity.toDomain() = ActivityLog(
    id = id,
    vehicleId = vehicleId,
    parkingId = parkingId,
    action = action,
    description = description,
    createdAt = createdAt
)

fun AppSettingsEntity.toDomain() = AppSettings(
    language = language,
    voiceEnabled = voiceEnabled,
    defaultMonthlyFee = defaultMonthlyFee,
    notificationEnabled = notificationEnabled
)

