package com.parkingmanager.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.parkingmanager.data.local.entity.NotificationEntity
import com.parkingmanager.domain.model.NotificationType
import java.time.Instant

@Dao
interface NotificationDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(notification: NotificationEntity): Long

    @Query("SELECT * FROM notifications WHERE parking_id = :parkingId AND notification_type = :type LIMIT 1")
    suspend fun getByParkingAndType(parkingId: Long, type: NotificationType): NotificationEntity?

    @Query("UPDATE notifications SET is_sent = 1, sent_at = :sentAt WHERE id = :id")
    suspend fun markSent(id: Long, sentAt: Instant)
}

