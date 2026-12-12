package com.parkingmanager.licensing.api

import com.parkingmanager.licensing.entitlement.AppVersionResponseDto
import com.parkingmanager.licensing.entitlement.CreateOrderRequestDto
import com.parkingmanager.licensing.entitlement.CreateOrderResponseDto
import com.parkingmanager.licensing.entitlement.DeviceEntitlementResponseDto
import com.parkingmanager.licensing.entitlement.RegisterDeviceRequestDto
import com.parkingmanager.licensing.entitlement.VerifyPaymentRequestDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface LicensingApi {
    @POST("api/v1/devices/register")
    suspend fun registerDevice(@Body body: RegisterDeviceRequestDto): DeviceEntitlementResponseDto

    @GET("api/v1/devices/status")
    suspend fun getDeviceStatus(@Query("deviceFingerprint") fingerprint: String): DeviceEntitlementResponseDto

    @POST("api/v1/payments/create-order")
    suspend fun createOrder(@Body body: CreateOrderRequestDto): CreateOrderResponseDto

    @POST("api/v1/payments/verify")
    suspend fun verifyPayment(@Body body: VerifyPaymentRequestDto): DeviceEntitlementResponseDto

    @GET("api/v1/app/version")
    suspend fun getLatestAppVersion(): AppVersionResponseDto
}

