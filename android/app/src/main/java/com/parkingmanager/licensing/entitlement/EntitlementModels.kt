package com.parkingmanager.licensing.entitlement

import kotlinx.serialization.Serializable

@Serializable
data class EntitlementPayload(
    val entitlementId: String,
    val deviceRef: String,
    val plan: String,
    val status: String,
    val issuedAt: String,
    val expiresAt: String
)

@Serializable
data class SignedEntitlementDto(
    val payload: EntitlementPayload,
    val payloadBase64: String,
    val signatureBase64: String,
    val publicKeySpkiBase64: String
)

@Serializable
data class DeviceEntitlementResponseDto(
    val deviceId: String,
    val deviceStatus: String,
    val trialStartAt: String,
    val trialEndAt: String,
    val activeSubscriptionEndAt: String? = null,
    val entitlement: SignedEntitlementDto
)

@Serializable
data class RegisterDeviceRequestDto(
    val deviceFingerprint: String
)

@Serializable
data class CreateOrderRequestDto(
    val deviceFingerprint: String
)

@Serializable
data class CreateOrderResponseDto(
    val provider: String = "CASHFREE",
    val transactionId: String,
    val orderId: String,
    val paymentSessionId: String,
    val amount: Int,
    val currency: String,
    val environment: String = "sandbox",
    val stubMode: Boolean = true
)

@Serializable
data class PreviousEntitlementDto(
    val payloadBase64: String,
    val signatureBase64: String
)

@Serializable
data class VerifyPaymentRequestDto(
    val deviceFingerprint: String,
    val orderId: String,
    val paymentId: String? = null,
    val previousEntitlement: PreviousEntitlementDto? = null
)

@Serializable
data class AppVersionResponseDto(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val apkUrl: String,
    val releaseNotes: String = "",
    val forceUpdate: Boolean = false
)

enum class AppAccessState {
    UNREGISTERED,
    ACTIVE_TRIAL,
    ACTIVE_SUBSCRIPTION,
    EXPIRED_READ_ONLY,
    BLOCKED
}

