package com.parkingmanager.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.parkingmanager.data.local.dao.ActivityLogDao
import com.parkingmanager.data.local.dao.AppSettingsDao
import com.parkingmanager.data.local.dao.NotificationDao
import com.parkingmanager.data.local.dao.ParkingRecordDao
import com.parkingmanager.data.local.dao.PaymentDao
import com.parkingmanager.data.local.dao.VehicleDao
import com.parkingmanager.data.local.entity.ActivityLogEntity
import com.parkingmanager.data.local.entity.AppSettingsEntity
import com.parkingmanager.data.local.entity.NotificationEntity
import com.parkingmanager.data.local.entity.ParkingRecordEntity
import com.parkingmanager.data.local.entity.PaymentEntity
import com.parkingmanager.data.local.entity.VehicleEntity

@Database(
    entities = [
        VehicleEntity::class,
        ParkingRecordEntity::class,
        PaymentEntity::class,
        NotificationEntity::class,
        ActivityLogEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(DatabaseConverters::class)
abstract class ParkingDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun parkingRecordDao(): ParkingRecordDao
    abstract fun paymentDao(): PaymentDao
    abstract fun notificationDao(): NotificationDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        const val DATABASE_NAME = "parking_manager.db"

        val CALLBACK = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Enforce at most one current (ACTIVE or EXPIRED) parking record per vehicle
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS idx_one_current_parking_per_vehicle
                    ON parking_records(vehicle_id)
                    WHERE parking_status IN ('ACTIVE', 'EXPIRED')
                    """.trimIndent()
                )
                // Enforce non-negative amounts via SQLite triggers
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS trg_parking_non_negative_amount
                    BEFORE INSERT ON parking_records
                    FOR EACH ROW
                    WHEN NEW.monthly_amount < 0
                    BEGIN
                        SELECT RAISE(ABORT, 'monthly_amount cannot be negative');
                    END;
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS trg_payment_non_negative_amount
                    BEFORE INSERT ON payments
                    FOR EACH ROW
                    WHEN NEW.amount < 0
                    BEGIN
                        SELECT RAISE(ABORT, 'payment amount cannot be negative');
                    END;
                    """.trimIndent()
                )
                val now = System.currentTimeMillis()
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO app_settings
                    (id, language, voice_enabled, default_monthly_fee, notification_enabled, created_at, updated_at)
                    VALUES (1, 'hi', 0, 500, 1, $now, $now)
                    """.trimIndent()
                )
            }
        }
    }
}

