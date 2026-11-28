package com.parkingmanager.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CalculateParkingExpiryUseCaseTest {

    private val useCase = CalculateParkingExpiryUseCase()

    @Test
    fun `standard month arithmetic 01 Jan to 01 Feb`() {
        val schedule = useCase(LocalDate.of(2026, 1, 1))
        assertEquals(LocalDate.of(2026, 2, 1), schedule.expiryDate)
        assertEquals(LocalDate.of(2026, 2, 4), schedule.graceEndDate)
        assertEquals(LocalDate.of(2026, 2, 5), schedule.deactivationDate)
    }

    @Test
    fun `end of month 31 Jan clamps to 28 Feb in non-leap year`() {
        val schedule = useCase(LocalDate.of(2026, 1, 31))
        assertEquals(LocalDate.of(2026, 2, 28), schedule.expiryDate)
        assertEquals(LocalDate.of(2026, 3, 3), schedule.graceEndDate)
    }

    @Test
    fun `end of month 31 Jan clamps to 29 Feb in leap year`() {
        val schedule = useCase(LocalDate.of(2024, 1, 31))
        assertEquals(LocalDate.of(2024, 2, 29), schedule.expiryDate)
    }

    @Test
    fun `31 Mar clamps to 30 Apr`() {
        val schedule = useCase(LocalDate.of(2026, 3, 31))
        assertEquals(LocalDate.of(2026, 4, 30), schedule.expiryDate)
        assertEquals(LocalDate.of(2026, 5, 3), schedule.graceEndDate)
        assertEquals(LocalDate.of(2026, 5, 4), schedule.deactivationDate)
    }
}

