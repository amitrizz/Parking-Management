package com.parkingmanager.domain.repository

import com.parkingmanager.domain.model.ActivityLog
import com.parkingmanager.domain.model.AppSettings
import com.parkingmanager.domain.model.ParkingRecord
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.Payment
import com.parkingmanager.domain.model.Vehicle
import com.parkingmanager.domain.model.VehicleType
import com.parkingmanager.domain.model.VehicleWithCurrentParking
import kotlinx.coroutines.flow.Flow

interface ParkingRepository {
    fun observeVehiclesWithParking(query: String = ""): Flow<List<VehicleWithCurrentParking>>
    fun observeActiveCount(): Flow<Int>
    fun observeGraceCount(): Flow<Int>
    fun observeByStatus(status: ParkingStatus): Flow<List<ParkingRecord>>
    fun observeAllPayments(): Flow<List<Payment>>
    fun observePaymentsForParking(parkingId: Long): Flow<List<Payment>>
    fun observeActivityLogs(): Flow<List<ActivityLog>>
    fun observeVehicleHistory(vehicleId: Long): Flow<List<ParkingRecord>>
    fun observeSettings(): Flow<AppSettings>

    suspend fun getVehicleById(id: Long): Vehicle?
    suspend fun getVehicleByNumber(rawNumber: String): Vehicle?
    suspend fun registerVehicle(
        rawNumber: String,
        vehicleType: VehicleType,
        imagePath: String?
    ): Result<Vehicle>
    suspend fun updateVehicle(vehicle: Vehicle): Result<Unit>
    suspend fun updateSettings(settings: AppSettings)
}

