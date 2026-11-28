package com.parkingmanager.domain.usecase

import javax.inject.Inject

class NormalizeVehicleNumberUseCase @Inject constructor() {
    /**
     * Strips spaces and special characters, and converts to uppercase.
     * Example: "mh 12-ab 1234" -> "MH12AB1234"
     */
    operator fun invoke(rawNumber: String): String {
        return rawNumber
            .uppercase()
            .replace(Regex("[^A-Z0-9]"), "")
    }

    fun isValidIndianPlate(normalized: String): Boolean {
        if (normalized.isBlank()) return false
        val standardPlate = Regex("^[A-Z]{2}[0-9]{1,2}[A-Z]{0,3}[0-9]{4}$")
        val bhSeriesPlate = Regex("^[0-9]{2}BH[0-9]{4}[A-Z]{1,2}$")
        return standardPlate.matches(normalized) || bhSeriesPlate.matches(normalized)
    }
}

