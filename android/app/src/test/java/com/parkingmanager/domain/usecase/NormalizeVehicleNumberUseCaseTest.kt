package com.parkingmanager.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NormalizeVehicleNumberUseCaseTest {

    private val useCase = NormalizeVehicleNumberUseCase()

    @Test
    fun `normalizes spaces dashes and lowercase`() {
        assertEquals("MH12AB1234", useCase("  mh 12-ab 1234 "))
        assertEquals("DL01CA9999", useCase("dl.01.ca.9999"))
    }

    @Test
    fun `validates standard Indian and BH series plates`() {
        assertTrue(useCase.isValidIndianPlate("MH12AB1234"))
        assertTrue(useCase.isValidIndianPlate("UP32Z0001"))
        assertTrue(useCase.isValidIndianPlate("24BH1234AB"))
        assertFalse(useCase.isValidIndianPlate("INVALID"))
        assertFalse(useCase.isValidIndianPlate(""))
    }
}

