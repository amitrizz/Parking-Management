package com.parkingmanager.data.repository

import androidx.room.withTransaction
import com.parkingmanager.core.database.ParkingDatabase
import com.parkingmanager.data.local.entity.ActivityLogEntity
import com.parkingmanager.data.local.entity.AppSettingsEntity
import com.parkingmanager.data.local.entity.VehicleEntity
import com.parkingmanager.data.local.mapper.toDomain
import com.parkingmanager.data.local.mapper.toEntity
import com.parkingmanager.domain.model.ActivityLog
import com.parkingmanager.domain.model.AppSettings
import com.parkingmanager.domain.model.ParkingRecord
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.Payment
import com.parkingmanager.domain.model.Vehicle
import com.parkingmanager.domain.model.VehicleType
import com.parkingmanager.domain.model.VehicleWithCurrentParking
import com.parkingmanager.domain.repository.ParkingRepository
import com.parkingmanager.domain.usecase.NormalizeVehicleNumberUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ParkingRepositoryImpl @Inject constructor(
    private val db: ParkingDatabase,
    private val normalizeVehicleNumber: NormalizeVehicleNumberUseCase
) : ParkingRepository {

    override fun observeVehiclesWithParking(query: String): Flow<List<VehicleWithCurrentParking>> {
        val normalizedQuery = normalizeVehicleNumber(query)
        val vehiclesFlow = if (normalizedQuery.isBlank()) {
            db.vehicleDao().observeAll()
        } else {
            db.vehicleDao().searchByNumber(normalizedQuery)
        }
        return combine(vehiclesFlow, db.parkingRecordDao().observeAll()) { vehicles, parkings ->
            val currentByVehicle = parkings
                .filter { it.parkingStatus == ParkingStatus.ACTIVE || it.parkingStatus == ParkingStatus.EXPIRED }
                .associateBy { it.vehicleId }
            vehicles.map { v ->
                VehicleWithCurrentParking(
                    vehicle = v.toDomain(),
                    currentParking = currentByVehicle[v.id]?.toDomain()
                )
            }
        }
    }

    override fun observeActiveCount(): Flow<Int> =
        db.parkingRecordDao().observeCountByStatus(ParkingStatus.ACTIVE)

    override fun observeGraceCount(): Flow<Int> =
        db.parkingRecordDao().observeCountByStatus(ParkingStatus.EXPIRED)

    override fun observeByStatus(status: ParkingStatus): Flow<List<ParkingRecord>> =
        db.parkingRecordDao().observeByStatus(status).map { list -> list.map { it.toDomain() } }

    override fun observeAllPayments(): Flow<List<Payment>> =
        db.paymentDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observePaymentsForParking(parkingId: Long): Flow<List<Payment>> =
        db.paymentDao().observeForParking(parkingId).map { list -> list.map { it.toDomain() } }

    override fun observeActivityLogs(): Flow<List<ActivityLog>> =
        db.activityLogDao().observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeVehicleHistory(vehicleId: Long): Flow<List<ParkingRecord>> =
        db.parkingRecordDao().observeHistoryForVehicle(vehicleId).map { list -> list.map { it.toDomain() } }

    override fun observeSettings(): Flow<AppSettings> =
        db.appSettingsDao().observeSettings().map { it?.toDomain() ?: AppSettings() }

    override suspend fun getVehicleById(id: Long): Vehicle? =
        db.vehicleDao().getById(id)?.toDomain()

    override suspend fun getVehicleByNumber(rawNumber: String): Vehicle? {
        val normalized = normalizeVehicleNumber(rawNumber)
        return db.vehicleDao().getByNumber(normalized)?.toDomain()
    }

    override suspend fun registerVehicle(
        rawNumber: String,
        vehicleType: VehicleType,
        imagePath: String?
    ): Result<Vehicle> = runCatching {
        val normalized = normalizeVehicleNumber(rawNumber)
        require(normalized.isNotBlank()) { "Vehicle number cannot be blank" }

        db.withTransaction {
            val existing = db.vehicleDao().getByNumber(normalized)
            check(existing == null) { "Vehicle $normalized is already registered" }

            val now = Instant.now()
            val entity = VehicleEntity(
                vehicleNumber = normalized,
                vehicleType = vehicleType,
                imagePath = imagePath,
                createdAt = now,
                updatedAt = now
            )
            val id = db.vehicleDao().insert(entity)

            db.activityLogDao().insert(
                ActivityLogEntity(
                    vehicleId = id,
                    parkingId = null,
                    action = "VEHICLE_REGISTERED",
                    description = "Vehicle $normalized ($vehicleType) registered",
                    createdAt = now
                )
            )
            entity.copy(id = id).toDomain()
        }
    }

    override suspend fun updateVehicle(vehicle: Vehicle): Result<Unit> = runCatching {
        val normalized = normalizeVehicleNumber(vehicle.vehicleNumber)
        require(normalized.isNotBlank()) { "Vehicle number cannot be blank" }
        val updated = vehicle.copy(vehicleNumber = normalized, updatedAt = Instant.now())
        db.vehicleDao().update(updated.toEntity())
    }

    override suspend fun updateSettings(settings: AppSettings) {
        val existing = db.appSettingsDao().getSettings()
        val now = Instant.now()
        db.appSettingsDao().upsert(
            AppSettingsEntity(
                id = 1,
                language = settings.language,
                voiceEnabled = settings.voiceEnabled,
                defaultMonthlyFee = settings.defaultMonthlyFee,
                notificationEnabled = settings.notificationEnabled,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
    }
}

