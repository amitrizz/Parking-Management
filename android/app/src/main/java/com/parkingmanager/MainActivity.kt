package com.parkingmanager

import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.parkingmanager.core.navigation.NavRoute
import com.parkingmanager.core.ui.theme.ParkingManagerTheme
import com.parkingmanager.feature.MainViewModel
import com.parkingmanager.feature.dashboard.DashboardScreen
import com.parkingmanager.feature.history.HistoryScreen
import com.parkingmanager.feature.onboarding.OnboardingScreen
import com.parkingmanager.feature.payment.PaymentsScreen
import com.parkingmanager.feature.scanner.ScannerScreen
import com.parkingmanager.feature.settings.SettingsScreen
import com.parkingmanager.feature.subscription.SubscriptionScreen
import com.parkingmanager.feature.vehicle.VehicleDetailScreen
import com.parkingmanager.feature.vehicle.VehiclesScreen
import com.parkingmanager.licensing.entitlement.AppAccessState
import com.parkingmanager.recognition.ocr.OfflinePlateRecognizer
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var plateRecognizer: OfflinePlateRecognizer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ParkingManagerTheme {
                ParkingManagerApp(plateRecognizer = plateRecognizer)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParkingManagerApp(
    plateRecognizer: OfflinePlateRecognizer,
    viewModel: MainViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val accessState by viewModel.accessState.collectAsState()
    val subscriptionEndDate by viewModel.subscriptionEndDate.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val activeCount by viewModel.activeCount.collectAsState()
    val graceCount by viewModel.graceCount.collectAsState()
    val graceRecords by viewModel.graceRecords.collectAsState()
    val vehicles by viewModel.vehiclesWithParking.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val payments by viewModel.allPayments.collectAsState()
    val logs by viewModel.activityLogs.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val scannedPlate by viewModel.scannedPlate.collectAsState()
    val pendingOrderId by viewModel.pendingOrderId.collectAsState()

    var openAddDialogOnVehicles by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Keep Onboarding <-> Home transitions clean without mutating startDestination
    LaunchedEffect(accessState) {
        if (accessState == AppAccessState.UNREGISTERED && currentRoute != NavRoute.Onboarding.route) {
            navController.navigate(NavRoute.Onboarding.route) {
                popUpTo(0) { inclusive = true }
            }
        } else if (accessState != AppAccessState.UNREGISTERED && currentRoute == NavRoute.Onboarding.route) {
            navController.navigate(NavRoute.Home.route) {
                popUpTo(NavRoute.Onboarding.route) { inclusive = true }
            }
        }
    }

    val mainTabRoutes = setOf(
        NavRoute.Home.route,
        NavRoute.Vehicles.route,
        NavRoute.Subscription.route,
        NavRoute.Payments.route
    )
    val isMainTab = currentRoute in mainTabRoutes
    val showTopBar = currentRoute != NavRoute.Onboarding.route
    val showBackButton = showTopBar && !isMainTab

    val topTitle = when (currentRoute) {
        NavRoute.Vehicles.route -> stringResource(R.string.nav_vehicles)
        NavRoute.Payments.route -> stringResource(R.string.nav_payments)
        NavRoute.History.route -> stringResource(R.string.nav_history)
        NavRoute.Settings.route -> stringResource(R.string.nav_settings)
        NavRoute.Subscription.route -> stringResource(R.string.settings_subscription)
        NavRoute.Scanner.route -> stringResource(R.string.dashboard_scan_plate)
        NavRoute.VehicleDetail.route -> stringResource(R.string.nav_vehicles)
        else -> stringResource(R.string.app_name)
    }

    val canWrite = accessState == AppAccessState.ACTIVE_TRIAL ||
        accessState == AppAccessState.ACTIVE_SUBSCRIPTION

    val baseContext = LocalContext.current
    val registryOwner = LocalActivityResultRegistryOwner.current
    val localizedContext = remember(settings.language, baseContext) {
        val locale = Locale(settings.language)
        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        val resContext = baseContext.createConfigurationContext(config)
        object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = resContext.resources
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalActivityResultRegistryOwner provides (registryOwner ?: (baseContext as androidx.activity.result.ActivityResultRegistryOwner))
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (showTopBar) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            titleContentColor = Color.White,
                            navigationIconContentColor = Color.White,
                            actionIconContentColor = Color.White
                        ),
                        navigationIcon = {
                            if (showBackButton) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        },
                        title = { Text(topTitle, fontWeight = FontWeight.Bold) },
                        actions = {
                            OutlinedButton(
                                onClick = {
                                    val nextLang = if (settings.language == "hi") "en" else "hi"
                                    viewModel.saveSettings(settings.copy(language = nextLang))
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Text(
                                    text = if (settings.language == "hi") "EN" else "हिन्दी",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (currentRoute != NavRoute.History.route) {
                                IconButton(onClick = { navController.navigate(NavRoute.History.route) }) {
                                    Icon(Icons.Default.History, contentDescription = stringResource(R.string.nav_history))
                                }
                            }
                            if (currentRoute != NavRoute.Settings.route) {
                                IconButton(onClick = { navController.navigate(NavRoute.Settings.route) }) {
                                    Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.nav_settings))
                                }
                            }
                        }
                    )
                }
            },
        bottomBar = {
            if (isMainTab) {
                NavigationBar(containerColor = Color.White, tonalElevation = 4.dp) {
                    val items = listOf(
                        Triple(NavRoute.Home.route, R.string.nav_home, Icons.Default.Home),
                        Triple(NavRoute.Vehicles.route, R.string.nav_vehicles, Icons.Default.TwoWheeler),
                        Triple(NavRoute.Subscription.route, R.string.nav_subscription, Icons.Default.CardMembership),
                        Triple(NavRoute.Payments.route, R.string.nav_payments, Icons.Default.CurrencyRupee)
                    )
                    items.forEach { (route, labelId, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = Color(0xFF64748B),
                                unselectedTextColor = Color(0xFF64748B)
                            ),
                            onClick = {
                                if (currentRoute != route) {
                                    navController.navigate(route) {
                                        popUpTo(NavRoute.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(icon, contentDescription = stringResource(labelId)) },
                            label = { Text(stringResource(labelId)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoute.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavRoute.Onboarding.route) {
                OnboardingScreen(
                    selectedLanguage = settings.language,
                    onSelectLanguage = { lang -> viewModel.saveSettings(settings.copy(language = lang)) },
                    onStartTrial = { viewModel.activateTrial() }
                )
            }
            composable(NavRoute.Home.route) {
                DashboardScreen(
                    activeCount = activeCount,
                    graceCount = graceCount,
                    totalCollected = payments.sumOf { it.amount },
                    graceRecords = graceRecords,
                    accessState = accessState,
                    subscriptionEndDate = subscriptionEndDate,
                    onScanPlateClick = { navController.navigate(NavRoute.Scanner.route) },
                    onAddVehicleClick = {
                        openAddDialogOnVehicles = true
                        navController.navigate(NavRoute.Vehicles.route) {
                            popUpTo(NavRoute.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenVehicles = {
                        navController.navigate(NavRoute.Vehicles.route) {
                            popUpTo(NavRoute.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onRenewGraceRecord = viewModel::renewParkingSubscription,
                    onOpenSubscription = { navController.navigate(NavRoute.Subscription.route) }
                )
            }
            composable(NavRoute.Vehicles.route) {
                VehiclesScreen(
                    vehicles = vehicles,
                    searchQuery = searchQuery,
                    defaultMonthlyFee = settings.defaultMonthlyFee,
                    prefilledPlate = scannedPlate,
                    canWrite = canWrite,
                    openAddImmediately = openAddDialogOnVehicles,
                    onSearchChange = viewModel::updateSearchQuery,
                    onSaveVehicle = { number, type, fee, paidNow, method ->
                        viewModel.registerVehicleAndStartParking(number, type, fee, paidNow, method)
                        openAddDialogOnVehicles = false
                    },
                    onRenewParking = viewModel::renewParkingSubscription,
                    onRecordPayment = { id, amt, method ->
                        viewModel.recordCustomerPayment(id, amt, method, null)
                    },
                    onVehicleClick = { vehicleId ->
                        navController.navigate(NavRoute.VehicleDetail.create(vehicleId))
                    },
                    onClearPrefill = {
                        viewModel.setScannedPlate("")
                        openAddDialogOnVehicles = false
                    }
                )
            }
            composable(
                route = NavRoute.VehicleDetail.route,
                arguments = listOf(navArgument("vehicleId") { type = NavType.LongType })
            ) { entry ->
                val vehicleId = entry.arguments?.getLong("vehicleId") ?: 0L
                val target = vehicles.firstOrNull { it.vehicle.id == vehicleId }
                VehicleDetailScreen(
                    item = target,
                    canWrite = canWrite,
                    onRenew = viewModel::renewParkingSubscription,
                    onRecordPayment = { id, amt, method ->
                        viewModel.recordCustomerPayment(id, amt, method, null)
                    }
                )
            }
            composable(NavRoute.Scanner.route) {
                ScannerScreen(
                    recognizer = plateRecognizer,
                    onPlateConfirmed = { plate ->
                        viewModel.setScannedPlate(plate)
                        navController.navigate(NavRoute.Vehicles.route) {
                            popUpTo(NavRoute.Home.route) { saveState = true }
                            launchSingleTop = true
                        }
                    },
                    onCancel = { navController.popBackStack() }
                )
            }
            composable(NavRoute.Payments.route) {
                PaymentsScreen(payments = payments)
            }
            composable(NavRoute.History.route) {
                HistoryScreen(logs = logs)
            }
            composable(NavRoute.Settings.route) {
                SettingsScreen(
                    settings = settings,
                    onUpdateSettings = viewModel::saveSettings,
                    onExportBackup = viewModel::exportBackup,
                    onRestoreBackup = viewModel::restoreBackup,
                    onOpenSubscription = { navController.navigate(NavRoute.Subscription.route) }
                )
            }
            composable(NavRoute.Subscription.route) {
                SubscriptionScreen(
                    accessState = accessState,
                    subscriptionEndDate = subscriptionEndDate,
                    pendingOrderId = pendingOrderId,
                    onBuySubscription = {
                        viewModel.startSubscriptionPurchase { checkoutUrl ->
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(checkoutUrl))
                            baseContext.startActivity(intent)
                        }
                    },
                    onVerifyPayment = { viewModel.verifyPendingSubscription() }
                )
            }
        }
    }
    }
}
