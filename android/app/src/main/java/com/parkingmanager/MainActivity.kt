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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.parkingmanager.core.navigation.NavRoute
import com.parkingmanager.core.ui.theme.ParkingManagerTheme
import com.parkingmanager.core.ui.theme.PmColors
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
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

@Composable
private fun ParkingManagerApp(
    plateRecognizer: OfflinePlateRecognizer,
    viewModel: MainViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val accessState by viewModel.accessState.collectAsState()
    val subscriptionEndDate by viewModel.subscriptionEndDate.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val vehicles by viewModel.vehiclesWithParking.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val payments by viewModel.allPayments.collectAsState()
    val logs by viewModel.activityLogs.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val scannedPlate by viewModel.scannedPlate.collectAsState()
    val pendingOrderId by viewModel.pendingOrderId.collectAsState()
    val availableUpdate by viewModel.availableUpdate.collectAsState()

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
    val showTopBar = currentRoute != NavRoute.Onboarding.route && currentRoute != NavRoute.Scanner.route
    val showBackButton = showTopBar && !isMainTab

    val topTitle = when (currentRoute) {
        NavRoute.Vehicles.route -> stringResource(R.string.nav_vehicles)
        NavRoute.Subscription.route -> stringResource(R.string.nav_subscription)
        NavRoute.Payments.route -> stringResource(R.string.nav_payments)
        NavRoute.History.route -> stringResource(R.string.nav_history)
        NavRoute.Settings.route -> stringResource(R.string.nav_settings)
        NavRoute.VehicleDetail.route -> stringResource(R.string.nav_vehicles)
        else -> stringResource(R.string.app_name)
    }

    val todayFormatted = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH))
    }

    val canWrite = accessState == AppAccessState.ACTIVE_TRIAL ||
        accessState == AppAccessState.ACTIVE_SUBSCRIPTION

    val baseContext = LocalContext.current
    val registryOwner = LocalActivityResultRegistryOwner.current
    val localizedConfig = remember(settings.language, baseContext) {
        Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale(settings.language))
        }
    }
    val localizedContext = remember(localizedConfig, baseContext) {
        val resContext = baseContext.createConfigurationContext(localizedConfig)
        object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = resContext.resources
        }
    }

    fun switchTab(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(NavRoute.Home.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalActivityResultRegistryOwner provides (registryOwner ?: (baseContext as androidx.activity.result.ActivityResultRegistryOwner))
    ) {
        Scaffold(
            containerColor = PmColors.Bg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (showTopBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PmColors.Bg)
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showBackButton) {
                            Surface(
                                onClick = { navController.popBackStack() },
                                shape = RoundedCornerShape(12.dp),
                                color = PmColors.Surface,
                                border = BorderStroke(1.dp, PmColors.Line),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = PmColors.Ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(PmColors.Primary)
                                    .clickable { switchTab(NavRoute.Home.route) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("P", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = topTitle,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = PmColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (currentRoute == NavRoute.Home.route) {
                                Text(
                                    text = todayFormatted,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = PmColors.Mute
                                )
                            }
                        }

                        // Segmented Language Pill (हिं | EN)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PmColors.SurfaceAlt)
                                .padding(3.dp)
                        ) {
                            val isHi = settings.language == "hi"
                            Surface(
                                onClick = { viewModel.saveSettings(settings.copy(language = "hi")) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isHi) PmColors.Surface else Color.Transparent
                            ) {
                                Text(
                                    text = "हिं",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isHi) PmColors.Ink else PmColors.Mute,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                onClick = { viewModel.saveSettings(settings.copy(language = "en")) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (!isHi) PmColors.Surface else Color.Transparent
                            ) {
                                Text(
                                    text = "EN",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!isHi) PmColors.Ink else PmColors.Mute,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (currentRoute != NavRoute.Settings.route) {
                            Surface(
                                onClick = { navController.navigate(NavRoute.Settings.route) },
                                shape = RoundedCornerShape(12.dp),
                                color = PmColors.Surface,
                                border = BorderStroke(1.dp, PmColors.Line),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = stringResource(R.string.nav_settings),
                                        tint = PmColors.Ink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (isMainTab) {
                    Box(modifier = Modifier.fillMaxWidth().background(PmColors.Surface)) {
                        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                            HorizontalDivider(color = PmColors.Line)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BottomNavSlot(
                                    icon = Icons.Default.Home,
                                    label = stringResource(R.string.nav_home),
                                    selected = currentRoute == NavRoute.Home.route,
                                    onClick = { switchTab(NavRoute.Home.route) },
                                    modifier = Modifier.weight(1f)
                                )
                                BottomNavSlot(
                                    icon = Icons.Default.TwoWheeler,
                                    label = stringResource(R.string.nav_vehicles),
                                    selected = currentRoute == NavRoute.Vehicles.route,
                                    onClick = { switchTab(NavRoute.Vehicles.route) },
                                    modifier = Modifier.weight(1f)
                                )
                                // Center Floating Scan Slot
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clickable(enabled = canWrite) { navController.navigate(NavRoute.Scanner.route) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .offset(y = (-16).dp)
                                            .size(54.dp)
                                            .shadow(8.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(PmColors.Primary)
                                            .border(4.dp, PmColors.Bg, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.CameraAlt, contentDescription = "Scan", tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                    Text(
                                        text = stringResource(R.string.nav_scan),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PmColors.Mute,
                                        modifier = Modifier.offset(y = (-10).dp)
                                    )
                                }
                                BottomNavSlot(
                                    icon = Icons.Default.CardMembership,
                                    label = stringResource(R.string.nav_subscription),
                                    selected = currentRoute == NavRoute.Subscription.route,
                                    onClick = { switchTab(NavRoute.Subscription.route) },
                                    modifier = Modifier.weight(1f)
                                )
                                BottomNavSlot(
                                    icon = Icons.Default.CurrencyRupee,
                                    label = stringResource(R.string.nav_payments),
                                    selected = currentRoute == NavRoute.Payments.route,
                                    onClick = { switchTab(NavRoute.Payments.route) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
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
                        vehiclesWithParking = vehicles,
                        recentLogs = logs,
                        accessState = accessState,
                        subscriptionEndDate = subscriptionEndDate,
                        onScanPlateClick = { navController.navigate(NavRoute.Scanner.route) },
                        onAddVehicleClick = {
                            openAddDialogOnVehicles = true
                            switchTab(NavRoute.Vehicles.route)
                        },
                        onOpenVehicles = { switchTab(NavRoute.Vehicles.route) },
                        onOpenPayments = { switchTab(NavRoute.Payments.route) },
                        onOpenHistory = { navController.navigate(NavRoute.History.route) },
                        onOpenSettings = { navController.navigate(NavRoute.Settings.route) },
                        onRenewRecord = viewModel::renewParkingSubscription,
                        onOpenSubscription = { switchTab(NavRoute.Subscription.route) }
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
                        },
                        onEditVehicleNumber = { newNumber ->
                            viewModel.updateVehicleNumber(vehicleId, newNumber)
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
                        onOpenSubscription = { switchTab(NavRoute.Subscription.route) }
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

            availableUpdate?.let { update ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = {
                        if (!update.forceUpdate) viewModel.dismissUpdateDialog()
                    },
                    containerColor = PmColors.Surface,
                    title = {
                        Text(
                            text = "नया अपडेट उपलब्ध है (v${update.latestVersionName})",
                            fontWeight = FontWeight.Bold,
                            color = PmColors.Ink
                        )
                    },
                    text = {
                        Text(
                            text = update.releaseNotes.ifBlank { "ऐप का नया संस्करण उपलब्ध है। कृपया अपडेट करें।" },
                            color = PmColors.Mute
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(update.apkUrl))
                                baseContext.startActivity(intent)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("अपडेट करें")
                        }
                    },
                    dismissButton = {
                        if (!update.forceUpdate) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = viewModel::dismissUpdateDialog,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, PmColors.Line)
                            ) {
                                Text("बाद में", color = PmColors.Ink)
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun BottomNavSlot(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val color = if (selected) PmColors.Primary else PmColors.Mute
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.size(3.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
