package com.parkingmanager.domain.usecase

import java.time.LocalDate
import javax.inject.Inject

data class ExpirySchedule(
    val startDate: LocalDate,
    val expiryDate: LocalDate,
    val graceEndDate: LocalDate,
    val deactivationDate: LocalDate
)

class CalculateParkingExpiryUseCase @Inject constructor() {
    /**
     * Calendar-month arithmetic:
     * - 01 Jan -> 01 Feb
     * - 31 Jan -> 28 Feb (or 29 Feb in leap year)
     * - 31 Mar -> 30 Apr
     * Expiry date is exclusive; parking is valid until the end of (expiryDate - 1).
     * Grace period is 3 days: expiryDate + 1..3; deactivated on expiryDate + 4.
     */
    operator fun invoke(startDate: LocalDate): ExpirySchedule {
        val expiryDate = startDate.plusMonths(1)
        val graceEndDate = expiryDate.plusDays(3)
        val deactivationDate = expiryDate.plusDays(4)
        return ExpirySchedule(
            startDate = startDate,
            expiryDate = expiryDate,
            graceEndDate = graceEndDate,
            deactivationDate = deactivationDate
        )
    }
}

