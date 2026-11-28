package com.parkingmanager.core.navigation

sealed class NavRoute(val route: String) {
    data object Onboarding : NavRoute("onboarding")
    data object Home : NavRoute("home")
    data object Vehicles : NavRoute("vehicles")
    data object Payments : NavRoute("payments")
    data object History : NavRoute("history")
    data object Scanner : NavRoute("scanner")
    data object Settings : NavRoute("settings")
    data object Subscription : NavRoute("subscription")
    data object VehicleDetail : NavRoute("vehicle_detail/{vehicleId}") {
        fun create(vehicleId: Long) = "vehicle_detail/$vehicleId"
    }
}

