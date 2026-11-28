package com.parkingmanager.domain.usecase

import androidx.room.withTransaction
import com.parkingmanager.core.database.ParkingDatabase
import com.parkingmanager.data.local.entity.ActivityLogEntity
import com.parkingmanager.data.local.entity.PaymentEntity
import com.parkingmanager.data.local.mapper.toDomain
import com.parkingmanager.domain.model.Payment
import com.parkingmanager.domain.model.PaymentMethod
import com.parkingmanager.domain.model.PaymentStatus
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class RecordPaymentUseCase @Inject constructor(
    private val db: ParkingDatabase
) {
    suspend operator fun invoke(
        parkingId: Long,
        amount: Long,
        paymentMethod: PaymentMethod,
        paymentDate: LocalDate = LocalDate.now(),
        notes: String? = null
    ): Result<Payment> = runCatching {
        require(amount > 0) { "Payment amount must be positive" }

        db.withTransaction {
            val parking = db.parkingRecordDao().getById(parkingId)
                ?: error("Parking record $parkingId not found")
            val now = Instant.now()

            val paymentEntity = PaymentEntity(
                parkingId = parkingId,
                amount = amount,
                paymentMethod = paymentMethod,
                paymentDate = paymentDate,
                notes = notes,
                createdAt = now
            )
            val id = db.paymentDao().insert(paymentEntity)

            db.parkingRecordDao().update(
                parking.copy(
                    paymentStatus = PaymentStatus.PAID,
                    updatedAt = now
                )
            )

            db.activityLogDao().insert(
                ActivityLogEntity(
                    vehicleId = parking.vehicleId,
                    parkingId = parkingId,
                    action = "PAYMENT_RECORDED",
                    description = "Payment of ₹$amount recorded via $paymentMethod",
                    createdAt = now
                )
            )

            paymentEntity.copy(id = id).toDomain()
        }
    }
}

