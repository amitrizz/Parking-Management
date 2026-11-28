package com.parkingmanager.domain.usecase

import androidx.room.withTransaction
import com.parkingmanager.core.database.ParkingDatabase
import com.parkingmanager.core.notifications.NotificationHelper
import com.parkingmanager.data.local.entity.ActivityLogEntity
import com.parkingmanager.data.local.entity.NotificationEntity
import com.parkingmanager.domain.model.NotificationType
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.PaymentStatus
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

data class ReconciliationSummary(
    val expiredCount: Int,
    val deactivatedCount: Int,
    val notificationsTriggered: Int
)

class ReconcileExpiredParkingUseCase @Inject constructor(
    private val db: ParkingDatabase,
    private val notificationHelper: NotificationHelper
) {
    /**
     * Reconciles all ACTIVE / EXPIRED parking records against [today]:
     * - Day == expiryDate (or past): ACTIVE -> EXPIRED, triggers EXPIRY notification
     * - Days 1..3 after expiry while PENDING: triggers REMINDER_1..3
     * - Day >= expiryDate + 4 while PENDING: EXPIRED -> INACTIVE, triggers INACTIVE notification
     */
    suspend operator fun invoke(today: LocalDate = LocalDate.now()): ReconciliationSummary {
        var expiredCount = 0
        var deactivatedCount = 0
        var notificationsTriggered = 0

        val settings = db.appSettingsDao().getSettings()
        val notificationsEnabled = settings?.notificationEnabled ?: true

        val candidates = db.parkingRecordDao().getAllActiveOrGraceRecords()
        val now = Instant.now()

        for (record in candidates) {
            if (today.isBefore(record.expiryDate)) continue

            val daysSinceExpiry = ChronoUnit.DAYS.between(record.expiryDate, today)
            val vehicle = db.vehicleDao().getById(record.vehicleId) ?: continue

            db.withTransaction {
                if (daysSinceExpiry >= 4 && record.paymentStatus == PaymentStatus.PENDING) {
                    if (record.parkingStatus != ParkingStatus.INACTIVE) {
                        db.parkingRecordDao().update(
                            record.copy(
                                parkingStatus = ParkingStatus.INACTIVE,
                                updatedAt = now
                            )
                        )
                        db.activityLogDao().insert(
                            ActivityLogEntity(
                                vehicleId = record.vehicleId,
                                parkingId = record.id,
                                action = "PARKING_DEACTIVATED",
                                description = "Automatically deactivated after 3-day grace period",
                                createdAt = now
                            )
                        )
                        deactivatedCount++
                    }
                    if (triggerOnce(record.id, NotificationType.INACTIVE, today, now, notificationsEnabled) {
                            notificationHelper.showInactiveNotification(vehicle.vehicleNumber, record.id)
                        }
                    ) {
                        notificationsTriggered++
                    }
                } else {
                    if (record.parkingStatus == ParkingStatus.ACTIVE) {
                        db.parkingRecordDao().update(
                            record.copy(
                                parkingStatus = ParkingStatus.EXPIRED,
                                updatedAt = now
                            )
                        )
                        expiredCount++
                    }

                    if (triggerOnce(record.id, NotificationType.EXPIRY, record.expiryDate, now, notificationsEnabled) {
                            notificationHelper.showExpiryNotification(vehicle.vehicleNumber, record.id)
                        }
                    ) {
                        notificationsTriggered++
                    }

                    if (record.paymentStatus == PaymentStatus.PENDING && daysSinceExpiry in 1L..3L) {
                        val reminderType = when (daysSinceExpiry) {
                            1L -> NotificationType.REMINDER_1
                            2L -> NotificationType.REMINDER_2
                            else -> NotificationType.REMINDER_3
                        }
                        if (triggerOnce(record.id, reminderType, today, now, notificationsEnabled) {
                                notificationHelper.showReminderNotification(
                                    vehicleNumber = vehicle.vehicleNumber,
                                    parkingId = record.id,
                                    dayNumber = daysSinceExpiry.toInt()
                                )
                            }
                        ) {
                            notificationsTriggered++
                        }
                    }
                }
            }
        }

        return ReconciliationSummary(
            expiredCount = expiredCount,
            deactivatedCount = deactivatedCount,
            notificationsTriggered = notificationsTriggered
        )
    }

    private suspend fun triggerOnce(
        parkingId: Long,
        type: NotificationType,
        scheduledDate: LocalDate,
        now: Instant,
        notificationsEnabled: Boolean,
        show: () -> Unit
    ): Boolean {
        val existing = db.notificationDao().getByParkingAndType(parkingId, type)
        if (existing?.isSent == true) return false

        val rowId = existing?.id ?: db.notificationDao().insertIgnore(
            NotificationEntity(
                parkingId = parkingId,
                notificationType = type,
                scheduledDate = scheduledDate,
                isSent = false
            )
        )
        if (rowId <= 0 && existing == null) return false

        if (notificationsEnabled) {
            show()
        }
        val targetId = existing?.id ?: rowId
        db.notificationDao().markSent(targetId, now)
        return true
    }
}

