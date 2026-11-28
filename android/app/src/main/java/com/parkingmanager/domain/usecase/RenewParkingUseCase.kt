package com.parkingmanager.domain.usecase

import androidx.room.withTransaction
import com.parkingmanager.core.database.ParkingDatabase
import com.parkingmanager.data.local.entity.ActivityLogEntity
import com.parkingmanager.data.local.entity.ParkingRecordEntity
import com.parkingmanager.data.local.entity.PaymentEntity
import com.parkingmanager.data.local.mapper.toDomain
import com.parkingmanager.domain.model.ParkingRecord
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.PaymentMethod
import com.parkingmanager.domain.model.PaymentStatus
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class RenewParkingUseCase @Inject constructor(
    private val db: ParkingDatabase,
    private val calculateExpiry: CalculateParkingExpiryUseCase
) {
    /**
     * Renewal rules:
     * - Before expiry (ACTIVE): extends existing expiryDate by 1 calendar month.
     * - During grace period (EXPIRED): extends from previous expiryDate by 1 calendar month and restores ACTIVE.
     * - After INACTIVE: creates a NEW parking record linked via renewedFromId, preserving old history.
     */
    suspend operator fun invoke(
        parkingId: Long,
        amountPaid: Long,
        paymentMethod: PaymentMethod,
        today: LocalDate = LocalDate.now(),
        notes: String? = null
    ): Result<ParkingRecord> = runCatching {
        require(amountPaid >= 0) { "Amount cannot be negative" }

        db.withTransaction {
            val current = db.parkingRecordDao().getById(parkingId)
                ?: error("Parking record $parkingId not found")
            val now = Instant.now()

            val resultEntity: ParkingRecordEntity = when (current.parkingStatus) {
                ParkingStatus.ACTIVE, ParkingStatus.EXPIRED -> {
                    val nextSchedule = calculateExpiry(current.expiryDate)
                    val updated = current.copy(
                        expiryDate = nextSchedule.expiryDate,
                        graceEndDate = nextSchedule.graceEndDate,
                        parkingStatus = ParkingStatus.ACTIVE,
                        paymentStatus = PaymentStatus.PAID,
                        updatedAt = now
                    )
                    db.parkingRecordDao().update(updated)
                    updated
                }

                ParkingStatus.INACTIVE -> {
                    val activeCheck = db.parkingRecordDao().getCurrentForVehicle(current.vehicleId)
                    check(activeCheck == null) {
                        "Vehicle already has another active parking record"
                    }
                    val nextSchedule = calculateExpiry(today)
                    val newRecord = ParkingRecordEntity(
                        vehicleId = current.vehicleId,
                        startDate = nextSchedule.startDate,
                        expiryDate = nextSchedule.expiryDate,
                        graceEndDate = nextSchedule.graceEndDate,
                        monthlyAmount = if (amountPaid > 0) amountPaid else current.monthlyAmount,
                        parkingStatus = ParkingStatus.ACTIVE,
                        paymentStatus = PaymentStatus.PAID,
                        renewedFromId = current.id,
                        createdAt = now,
                        updatedAt = now
                    )
                    val newId = db.parkingRecordDao().insert(newRecord)
                    newRecord.copy(id = newId)
                }
            }

            if (amountPaid > 0) {
                db.paymentDao().insert(
                    PaymentEntity(
                        parkingId = resultEntity.id,
                        amount = amountPaid,
                        paymentMethod = paymentMethod,
                        paymentDate = today,
                        notes = notes,
                        createdAt = now
                    )
                )
            }

            db.activityLogDao().insert(
                ActivityLogEntity(
                    vehicleId = resultEntity.vehicleId,
                    parkingId = resultEntity.id,
                    action = "PARKING_RENEWED",
                    description = "Renewed via $paymentMethod (₹$amountPaid). New expiry: ${resultEntity.expiryDate}",
                    createdAt = now
                )
            )

            resultEntity.toDomain()
        }
    }
}

