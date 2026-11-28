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

class CreateParkingRecordUseCase @Inject constructor(
    private val db: ParkingDatabase,
    private val calculateExpiry: CalculateParkingExpiryUseCase
) {
    suspend operator fun invoke(
        vehicleId: Long,
        startDate: LocalDate,
        monthlyAmount: Long,
        markPaidNow: Boolean,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        notes: String? = null
    ): Result<ParkingRecord> = runCatching {
        require(monthlyAmount >= 0) { "Monthly amount cannot be negative" }

        db.withTransaction {
            val existingCurrent = db.parkingRecordDao().getCurrentForVehicle(vehicleId)
            check(existingCurrent == null) {
                "Vehicle already has an active or grace-period parking record"
            }

            val schedule = calculateExpiry(startDate)
            val now = Instant.now()
            val paymentStatus = if (markPaidNow) PaymentStatus.PAID else PaymentStatus.PENDING

            val entity = ParkingRecordEntity(
                vehicleId = vehicleId,
                startDate = schedule.startDate,
                expiryDate = schedule.expiryDate,
                graceEndDate = schedule.graceEndDate,
                monthlyAmount = monthlyAmount,
                parkingStatus = ParkingStatus.ACTIVE,
                paymentStatus = paymentStatus,
                renewedFromId = null,
                createdAt = now,
                updatedAt = now
            )
            val id = db.parkingRecordDao().insert(entity)

            if (markPaidNow && monthlyAmount > 0) {
                db.paymentDao().insert(
                    PaymentEntity(
                        parkingId = id,
                        amount = monthlyAmount,
                        paymentMethod = paymentMethod,
                        paymentDate = startDate,
                        notes = notes,
                        createdAt = now
                    )
                )
            }

            db.activityLogDao().insert(
                ActivityLogEntity(
                    vehicleId = vehicleId,
                    parkingId = id,
                    action = "PARKING_CREATED",
                    description = "Parking started from $startDate to ${schedule.expiryDate} (₹$monthlyAmount, $paymentStatus)",
                    createdAt = now
                )
            )

            entity.copy(id = id).toDomain()
        }
    }
}

