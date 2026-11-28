package com.parkingmanager.domain.model

enum class VehicleType {
    BIKE,
    CAR
}

enum class ParkingStatus {
    ACTIVE,
    EXPIRED,
    INACTIVE
}

enum class PaymentStatus {
    PAID,
    PENDING
}

enum class PaymentMethod {
    CASH,
    UPI,
    OTHER
}

enum class NotificationType {
    EXPIRY,
    REMINDER_1,
    REMINDER_2,
    REMINDER_3,
    INACTIVE
}

