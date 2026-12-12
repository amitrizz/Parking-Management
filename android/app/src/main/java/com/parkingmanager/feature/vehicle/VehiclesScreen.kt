package com.parkingmanager.feature.vehicle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.R
import com.parkingmanager.core.ui.components.SimpleConfirmDialog
import com.parkingmanager.core.ui.components.StatusBadge
import com.parkingmanager.core.ui.theme.PmColors
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.PaymentMethod
import com.parkingmanager.domain.model.VehicleType
import com.parkingmanager.domain.model.VehicleWithCurrentParking
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun VehiclesScreen(
    vehicles: List<VehicleWithCurrentParking>,
    searchQuery: String,
    defaultMonthlyFee: Long,
    prefilledPlate: String,
    canWrite: Boolean,
    openAddImmediately: Boolean,
    onSearchChange: (String) -> Unit,
    onSaveVehicle: (String, VehicleType, Long, Boolean, PaymentMethod) -> Unit,
    onRenewParking: (Long, Long, PaymentMethod) -> Unit,
    onRecordPayment: (Long, Long, PaymentMethod) -> Unit,
    onVehicleClick: (Long) -> Unit = {},
    onClearPrefill: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(openAddImmediately || prefilledPlate.isNotBlank()) }
    var renewTarget by remember { mutableStateOf<VehicleWithCurrentParking?>(null) }
    var statusFilter by remember { mutableStateOf<ParkingStatus?>(null) }

    val filteredVehicles = remember(vehicles, statusFilter) {
        if (statusFilter == null) vehicles
        else vehicles.filter { it.currentParking?.parkingStatus == statusFilter }
    }

    LaunchedEffect(prefilledPlate) {
        if (prefilledPlate.isNotBlank()) showAddDialog = true
    }

    val allCount = vehicles.size
    val activeCount = vehicles.count { it.currentParking?.parkingStatus == ParkingStatus.ACTIVE }
    val graceCount = vehicles.count { it.currentParking?.parkingStatus == ParkingStatus.EXPIRED }
    val inactiveCount = vehicles.count { it.currentParking?.parkingStatus == ParkingStatus.INACTIVE }
    val today = LocalDate.now()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PmColors.Bg)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        // Search bar + Add button side-by-side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PmColors.Mute) },
                placeholder = { Text(stringResource(R.string.search_vehicle_hint), fontSize = 14.5.sp, color = PmColors.Mute) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = PmColors.Surface,
                    unfocusedContainerColor = PmColors.Surface,
                    focusedBorderColor = PmColors.Primary,
                    unfocusedBorderColor = PmColors.Line
                ),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            if (canWrite) {
                Surface(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    color = PmColors.Primary,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.dashboard_add_vehicle), tint = Color.White)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Segmented Filter Tab Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(PmColors.SurfaceAlt)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentedFilterTab(
                label = "${stringResource(R.string.filter_all)} $allCount",
                selected = statusFilter == null,
                onClick = { statusFilter = null },
                modifier = Modifier.weight(1f)
            )
            SegmentedFilterTab(
                label = "${stringResource(R.string.filter_active)} $activeCount",
                selected = statusFilter == ParkingStatus.ACTIVE,
                onClick = { statusFilter = ParkingStatus.ACTIVE },
                modifier = Modifier.weight(1f)
            )
            SegmentedFilterTab(
                label = "${stringResource(R.string.filter_grace)} $graceCount",
                selected = statusFilter == ParkingStatus.EXPIRED,
                onClick = { statusFilter = ParkingStatus.EXPIRED },
                modifier = Modifier.weight(1f)
            )
            SegmentedFilterTab(
                label = "${stringResource(R.string.filter_inactive)} $inactiveCount",
                selected = statusFilter == ParkingStatus.INACTIVE,
                onClick = { statusFilter = ParkingStatus.INACTIVE },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
                    border = BorderStroke(1.dp, PmColors.Line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (filteredVehicles.isEmpty()) {
                        Text(
                            text = stringResource(R.string.no_vehicles_found),
                            color = PmColors.Mute,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(28.dp)
                        )
                    } else {
                        Column {
                            filteredVehicles.forEachIndexed { idx, item ->
                                val p = item.currentParking
                                val dueText = if (p != null) {
                                    val daysLeft = ChronoUnit.DAYS.between(today, p.expiryDate)
                                    when {
                                        daysLeft > 0 -> stringResource(R.string.expires_in_days, daysLeft)
                                        daysLeft == 0L -> stringResource(R.string.expires_today)
                                        else -> stringResource(R.string.ended_days_ago, -daysLeft)
                                    }
                                } else {
                                    stringResource(R.string.no_active_parking)
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onVehicleClick(item.vehicle.id) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(PmColors.SurfaceAlt),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (item.vehicle.vehicleType == VehicleType.CAR) Icons.Default.DirectionsCar else Icons.Default.TwoWheeler,
                                            contentDescription = null,
                                            tint = PmColors.Mute
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.vehicle.vehicleNumber,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PmColors.Ink
                                        )
                                        Text(
                                            text = dueText,
                                            fontSize = 13.sp,
                                            color = PmColors.Mute
                                        )
                                    }
                                    if (p != null) {
                                        val (bg, fg, lbl) = when (p.parkingStatus) {
                                            ParkingStatus.ACTIVE -> Triple(PmColors.GreenBg, PmColors.Green, stringResource(R.string.filter_active))
                                            ParkingStatus.EXPIRED -> Triple(PmColors.AmberBg, PmColors.Amber, stringResource(R.string.filter_grace))
                                            ParkingStatus.INACTIVE -> Triple(PmColors.RedBg, PmColors.Red, stringResource(R.string.filter_inactive))
                                        }
                                        StatusBadge(text = lbl, containerColor = bg, contentColor = fg)
                                    }
                                }
                                if (idx < filteredVehicles.lastIndex) {
                                    HorizontalDivider(color = PmColors.Line)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddVehicleDialog(
            initialPlate = prefilledPlate,
            defaultFee = defaultMonthlyFee,
            onDismiss = {
                showAddDialog = false
                onClearPrefill()
            },
            onSave = { number, type, fee, paidNow, method ->
                onSaveVehicle(number, type, fee, paidNow, method)
                showAddDialog = false
                onClearPrefill()
            }
        )
    }

    renewTarget?.let { target ->
        val parking = target.currentParking
        if (parking != null) {
            SimpleConfirmDialog(
                title = stringResource(R.string.renew_parking),
                message = "${target.vehicle.vehicleNumber} — ₹${parking.monthlyAmount} (Cash) नवीनीकरण की पुष्टि करें?",
                onConfirm = {
                    onRenewParking(parking.id, parking.monthlyAmount, PaymentMethod.CASH)
                    renewTarget = null
                },
                onDismiss = { renewTarget = null }
            )
        }
    }
}

@Composable
private fun SegmentedFilterTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) PmColors.Surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) PmColors.Ink else PmColors.Mute,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        )
    }
}

@Composable
private fun AddVehicleDialog(
    initialPlate: String,
    defaultFee: Long,
    onDismiss: () -> Unit,
    onSave: (String, VehicleType, Long, Boolean, PaymentMethod) -> Unit
) {
    var number by remember { mutableStateOf(initialPlate) }
    var vehicleType by remember { mutableStateOf(VehicleType.BIKE) }
    var feeText by remember { mutableStateOf(defaultFee.toString()) }
    var paidNow by remember { mutableStateOf(true) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    val today = LocalDate.now()
    val nextMonth = today.plusMonths(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PmColors.Bg,
        title = { Text(stringResource(R.string.dashboard_add_vehicle), fontWeight = FontWeight.Bold, color = PmColors.Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it.uppercase() },
                    label = { Text(stringResource(R.string.vehicle_number)) },
                    placeholder = { Text(stringResource(R.string.vehicle_number_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PmColors.Surface,
                        unfocusedContainerColor = PmColors.Surface,
                        focusedBorderColor = PmColors.Primary,
                        unfocusedBorderColor = PmColors.Line
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PmColors.SurfaceAlt)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val bikeSel = vehicleType == VehicleType.BIKE
                    Surface(
                        onClick = { vehicleType = VehicleType.BIKE },
                        shape = RoundedCornerShape(9.dp),
                        color = if (bikeSel) PmColors.Surface else Color.Transparent,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            stringResource(R.string.vehicle_bike),
                            color = if (bikeSel) PmColors.Primary else PmColors.Mute,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                    val carSel = vehicleType == VehicleType.CAR
                    Surface(
                        onClick = { vehicleType = VehicleType.CAR },
                        shape = RoundedCornerShape(9.dp),
                        color = if (carSel) PmColors.Surface else Color.Transparent,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            stringResource(R.string.vehicle_car),
                            color = if (carSel) PmColors.Primary else PmColors.Mute,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.monthly_fee)) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = PmColors.Surface,
                        unfocusedContainerColor = PmColors.Surface,
                        focusedBorderColor = PmColors.Primary,
                        unfocusedBorderColor = PmColors.Line
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = paidNow, onCheckedChange = { paidNow = it })
                    Text(stringResource(R.string.payment_paid), fontSize = 15.sp, color = PmColors.Ink)
                }
                if (paidNow) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PmColors.SurfaceAlt)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            val selected = paymentMethod == method
                            Surface(
                                onClick = { paymentMethod = method },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) PmColors.Surface else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = method.name,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) PmColors.Primary else PmColors.Mute,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
                    border = BorderStroke(1.dp, PmColors.Line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.period_label), fontSize = 13.sp, color = PmColors.Mute)
                            Text("$today → $nextMonth", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.total_due), fontSize = 13.sp, color = PmColors.Mute)
                            Text("₹${feeText.ifBlank { "0" }}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fee = feeText.toLongOrNull() ?: defaultFee
                    if (number.isNotBlank()) {
                        onSave(number, vehicleType, fee, paidNow, paymentMethod)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PmColors.Primary),
                modifier = Modifier.heightIn(min = 46.dp)
            ) {
                Text(stringResource(R.string.save_vehicle), fontSize = 14.5.sp)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, PmColors.Line),
                modifier = Modifier.heightIn(min = 46.dp)
            ) {
                Text(stringResource(R.string.cancel), fontSize = 14.5.sp, color = PmColors.Ink)
            }
        }
    )
}
