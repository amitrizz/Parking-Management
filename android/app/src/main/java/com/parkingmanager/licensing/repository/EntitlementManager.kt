package com.parkingmanager.licensing.repository

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.parkingmanager.licensing.api.LicensingApi
import com.parkingmanager.licensing.entitlement.AppAccessState
import com.parkingmanager.licensing.entitlement.CreateOrderRequestDto
import com.parkingmanager.licensing.entitlement.DeviceEntitlementResponseDto
import com.parkingmanager.licensing.entitlement.PreviousEntitlementDto
import com.parkingmanager.licensing.entitlement.RegisterDeviceRequestDto
import com.parkingmanager.licensing.entitlement.SignedEntitlementDto
import com.parkingmanager.licensing.entitlement.VerifyPaymentRequestDto
import com.parkingmanager.licensing.verifier.Ed25519EntitlementVerifier
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

private val Context.licensingDataStore by preferencesDataStore(name = "licensing_cache")

@Singleton
class EntitlementManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: LicensingApi,
    private val verifier: Ed25519EntitlementVerifier
) {
    private val keyPayload = stringPreferencesKey("ent_payload")
    private val keySig = stringPreferencesKey("ent_sig")
    private val keyPub = stringPreferencesKey("ent_pub")
    private val keyExpiresAt = stringPreferencesKey("ent_expires_at")
    private val keyLastSeenEpoch = longPreferencesKey("last_seen_epoch")

    @SuppressLint("HardwareIds")
    fun getDeviceFingerprint(): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "unknown_device"
        return "pm_android_$androidId"
    }

    val accessStateFlow: Flow<AppAccessState> = context.licensingDataStore.data.map { prefs ->
        val payloadB64 = prefs[keyPayload] ?: return@map AppAccessState.UNREGISTERED
        val sigB64 = prefs[keySig] ?: return@map AppAccessState.UNREGISTERED
        val pubB64 = prefs[keyPub] ?: return@map AppAccessState.UNREGISTERED
        val lastSeen = prefs[keyLastSeenEpoch] ?: 0L

        val nowMs = System.currentTimeMillis()
        // Clock rollback guard
        if (nowMs + 60_000L < lastSeen) {
            return@map AppAccessState.EXPIRED_READ_ONLY
        }

        val payload = verifier.verifyAndDecode(payloadB64, sigB64, pubB64)
            ?: return@map AppAccessState.EXPIRED_READ_ONLY

        val expiresAt = runCatching { Instant.parse(payload.expiresAt) }.getOrNull()
            ?: return@map AppAccessState.EXPIRED_READ_ONLY

        when {
            payload.status == "BLOCKED" -> AppAccessState.BLOCKED
            Instant.now().isAfter(expiresAt) || payload.status == "EXPIRED" ->
                AppAccessState.EXPIRED_READ_ONLY
            payload.plan == "TRIAL_7D" -> AppAccessState.ACTIVE_TRIAL
            payload.plan == "MONTHLY_30D" -> AppAccessState.ACTIVE_SUBSCRIPTION
            else -> AppAccessState.EXPIRED_READ_ONLY
        }
    }

    val subscriptionEndDateFlow: Flow<String?> = context.licensingDataStore.data.map { prefs ->
        val rawExpires = prefs[keyExpiresAt] ?: run {
            val payloadB64 = prefs[keyPayload] ?: return@map null
            val sigB64 = prefs[keySig] ?: return@map null
            val pubB64 = prefs[keyPub] ?: return@map null
            verifier.verifyAndDecode(payloadB64, sigB64, pubB64)?.expiresAt
        } ?: return@map null

        runCatching {
            val instant = Instant.parse(rawExpires)
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
                .withZone(ZoneId.systemDefault())
                .format(instant)
        }.getOrNull()
    }

    suspend fun recordCurrentClock() {
        val nowMs = System.currentTimeMillis()
        context.licensingDataStore.edit { prefs ->
            val prev = prefs[keyLastSeenEpoch] ?: 0L
            if (nowMs > prev) {
                prefs[keyLastSeenEpoch] = nowMs
            }
        }
    }

    suspend fun activateTrialOnline(): Result<DeviceEntitlementResponseDto> = runCatching {
        val res = api.registerDevice(RegisterDeviceRequestDto(getDeviceFingerprint()))
        cacheEntitlement(res.entitlement)
        res
    }

    suspend fun refreshOnline(): Result<DeviceEntitlementResponseDto> = runCatching {
        val res = api.getDeviceStatus(getDeviceFingerprint())
        cacheEntitlement(res.entitlement)
        res
    }

    suspend fun createSubscriptionOrder(): Result<com.parkingmanager.licensing.entitlement.CreateOrderResponseDto> =
        runCatching {
            api.createOrder(CreateOrderRequestDto(getDeviceFingerprint()))
        }

    suspend fun verifySubscriptionOrder(orderId: String): Result<DeviceEntitlementResponseDto> =
        runCatching {
            val fp = getDeviceFingerprint()
            val prefs = context.licensingDataStore.data.first()
            val prevPayload = prefs[keyPayload]
            val prevSig = prefs[keySig]
            val prev = if (prevPayload != null && prevSig != null) {
                PreviousEntitlementDto(prevPayload, prevSig)
            } else {
                null
            }
            val verified = api.verifyPayment(
                VerifyPaymentRequestDto(
                    deviceFingerprint = fp,
                    orderId = orderId,
                    paymentId = "cf_${System.currentTimeMillis()}",
                    previousEntitlement = prev
                )
            )
            cacheEntitlement(verified.entitlement)
            verified
        }

    suspend fun checkForAppUpdate(currentVersionCode: Int): com.parkingmanager.licensing.entitlement.AppVersionResponseDto? {
        return runCatching {
            val info = api.getLatestAppVersion()
            if (info.latestVersionCode > currentVersionCode) info else null
        }.getOrNull()
    }

    suspend fun canWriteBusinessData(): Boolean {
        val state = accessStateFlow.first()
        return state == AppAccessState.ACTIVE_TRIAL || state == AppAccessState.ACTIVE_SUBSCRIPTION
    }

    private suspend fun cacheEntitlement(entitlement: SignedEntitlementDto) {
        context.licensingDataStore.edit { prefs ->
            prefs[keyPayload] = entitlement.payloadBase64
            prefs[keySig] = entitlement.signatureBase64
            prefs[keyPub] = entitlement.publicKeySpkiBase64
            prefs[keyExpiresAt] = entitlement.payload.expiresAt
            prefs[keyLastSeenEpoch] = System.currentTimeMillis()
        }
    }
}

