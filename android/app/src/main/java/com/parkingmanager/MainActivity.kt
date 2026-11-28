package com.parkingmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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

    var openAddDialogOnVehicles by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val startDestination = if (accessState == AppAccessState.UNREGISTERED) {
        NavRoute.Onboarding.route
    } else {
        NavRoute.Home.route
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showChrome = currentRoute != NavRoute.Onboarding.route && currentRoute != NavRoute.Scanner.route

    val canWrite = accessState == AppAccessState.ACTIVE_TRIAL ||
        accessState == AppAccessState.ACTIVE_SUBSCRIPTION

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (showChrome) {
                TopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    actions = {
                        IconButton(onClick = { navController.navigate(NavRoute.Settings.route) }) {
                            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.nav_settings))
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showChrome) {
                NavigationBar {
                    val items = listOf(
                        Triple(NavRoute.Home.route, R.string.nav_home, Icons.Default.Home),
                        Triple(NavRoute.Vehicles.route, R.string.nav_vehicles, Icons.Default.DirectionsCar),
                        Triple(NavRoute.Payments.route, R.string.nav_payments, Icons.Default.Payments),
                        Triple(NavRoute.History.route, R.string.nav_history, Icons.Default.History)
                    )
                    items.forEach { (route, labelId, icon) ->
                        NavigationBarItem(
                            selected = currentRoute == route,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(NavRoute.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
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
            startDestination = startDestination,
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
                    graceRecords = graceRecords,
                    accessState = accessState,
                    onScanPlateClick = { navController.navigate(NavRoute.Scanner.route) },
                    onAddVehicleClick = {
                        openAddDialogOnVehicles = true
                        navController.navigate(NavRoute.Vehicles.route)
                    },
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
                    onClearPrefill = {
                        viewModel.setScannedPlate("")
                        openAddDialogOnVehicles = false
                    }
                )
            }
            composable(NavRoute.Scanner.route) {
                ScannerScreen(
                    recognizer = plateRecognizer,
                    onPlateConfirmed = { plate ->
                        viewModel.setScannedPlate(plate)
                        navController.navigate(NavRoute.Vehicles.route) {
                            popUpTo(NavRoute.Home.route)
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
                    onBuySubscription = viewModel::purchaseSubscription
                )
            }
        }
    }
}

