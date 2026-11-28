package com.parkingmanager.di

import android.content.Context
import androidx.room.Room
import com.parkingmanager.core.database.ParkingDatabase
import com.parkingmanager.data.local.dao.ActivityLogDao
import com.parkingmanager.data.local.dao.AppSettingsDao
import com.parkingmanager.data.local.dao.NotificationDao
import com.parkingmanager.data.local.dao.ParkingRecordDao
import com.parkingmanager.data.local.dao.PaymentDao
import com.parkingmanager.data.local.dao.VehicleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ParkingDatabase {
        return Room.databaseBuilder(
            context,
            ParkingDatabase::class.java,
            ParkingDatabase.DATABASE_NAME
        )
            .addCallback(ParkingDatabase.CALLBACK)
            .build()
    }

    @Provides fun provideVehicleDao(db: ParkingDatabase): VehicleDao = db.vehicleDao()
    @Provides fun provideParkingRecordDao(db: ParkingDatabase): ParkingRecordDao = db.parkingRecordDao()
    @Provides fun providePaymentDao(db: ParkingDatabase): PaymentDao = db.paymentDao()
    @Provides fun provideNotificationDao(db: ParkingDatabase): NotificationDao = db.notificationDao()
    @Provides fun provideActivityLogDao(db: ParkingDatabase): ActivityLogDao = db.activityLogDao()
    @Provides fun provideAppSettingsDao(db: ParkingDatabase): AppSettingsDao = db.appSettingsDao()
}

