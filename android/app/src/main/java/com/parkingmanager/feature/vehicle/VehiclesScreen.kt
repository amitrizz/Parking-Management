package com.parkingmanager.feature.vehicle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.R
import com.parkingmanager.core.ui.components.SimpleConfirmDialog
import com.parkingmanager.core.ui.components.StatusBadge
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.PaymentMethod
import com.parkingmanager.domain.model.PaymentStatus
import com.parkingmanager.domain.model.VehicleType
import com.parkingmanager.domain.model.VehicleWithCurrentParking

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

    Scaffold(
        floatingActionButton = {
            if (canWrite) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.dashboard_add_vehicle))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_vehicle_hint), fontSize = 18.sp) },
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("सभी") }
                )
                FilterChip(
                    selected = statusFilter == ParkingStatus.ACTIVE,
                    onClick = { statusFilter = ParkingStatus.ACTIVE },
                    label = { Text(stringResource(R.string.status_active)) }
                )
                FilterChip(
                    selected = statusFilter == ParkingStatus.EXPIRED,
                    onClick = { statusFilter = ParkingStatus.EXPIRED },
                    label = { Text(stringResource(R.string.status_expired)) }
                )
                FilterChip(
                    selected = statusFilter == ParkingStatus.INACTIVE,
                    onClick = { statusFilter = ParkingStatus.INACTIVE },
                    label = { Text(stringResource(R.string.status_inactive)) }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filteredVehicles, key = { it.vehicle.id }) { item ->
                    VehicleCard(
                        item = item,
                        canWrite = canWrite,
                        onCardClick = { onVehicleClick(item.vehicle.id) },
                        onRenewClick = { renewTarget = item },
                        onMarkPaidClick = { parkingId, amount ->
                            onRecordPayment(parkingId, amount, PaymentMethod.CASH)
                        }
                    )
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
private fun VehicleCard(
    item: VehicleWithCurrentParking,
    canWrite: Boolean,
    onCardClick: () -> Unit,
    onRenewClick: () -> Unit,
    onMarkPaidClick: (Long, Long) -> Unit
) {
    val parking = item.currentParking
    Card(
        onClick = onCardClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.vehicle.vehicleNumber,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                StatusBadge(
                    text = item.vehicle.vehicleType.name,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            if (parking != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val statusColor = when (parking.parkingStatus) {
                        ParkingStatus.ACTIVE -> Color(0xFFE8F5E9) to Color(0xFF1B5E20)
                        ParkingStatus.EXPIRED -> Color(0xFFFFF3E0) to Color(0xFFE65100)
                        ParkingStatus.INACTIVE -> Color(0xFFFFEBEE) to Color(0xFFB71C1C)
                    }
                    StatusBadge(
                        text = parking.parkingStatus.name,
                        containerColor = statusColor.first,
                        contentColor = statusColor.second
                    )
                    StatusBadge(
                        text = "${parking.paymentStatus.name} • ₹${parking.monthlyAmount}",
                        containerColor = Color(0xFFECEFF1),
                        contentColor = Color(0xFF263238)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("समाप्ति तिथि: ${parking.expiryDate}", fontSize = 16.sp)

                if (canWrite) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onRenewClick,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Text(" ${stringResource(R.string.renew_parking)}", fontSize = 16.sp)
                        }
                        if (parking.paymentStatus == PaymentStatus.PENDING) {
                            Button(
                                onClick = { onMarkPaidClick(parking.id, parking.monthlyAmount) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(stringResource(R.string.payment_record), fontSize = 16.sp)
                            }
                        }
                    }
                }
            }
        }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dashboard_add_vehicle), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it.uppercase() },
                    label = { Text(stringResource(R.string.vehicle_number)) },
                    placeholder = { Text(stringResource(R.string.vehicle_number_hint)) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val bikeSelected = vehicleType == VehicleType.BIKE
                    OutlinedButton(
                        onClick = { vehicleType = VehicleType.BIKE },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        border = BorderStroke(
                            1.5.dp,
                            if (bikeSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (bikeSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(
                            stringResource(R.string.vehicle_bike),
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = if (bikeSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    val carSelected = vehicleType == VehicleType.CAR
                    OutlinedButton(
                        onClick = { vehicleType = VehicleType.CAR },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        border = BorderStroke(
                            1.5.dp,
                            if (carSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (carSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text(
                            stringResource(R.string.vehicle_car),
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = if (carSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.monthly_fee)) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = paidNow, onCheckedChange = { paidNow = it })
                    Text(stringResource(R.string.payment_paid), fontSize = 18.sp)
                }
                if (paidNow) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { method ->
                            val selected = paymentMethod == method
                            OutlinedButton(
                                onClick = { paymentMethod = method },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                border = BorderStroke(
                                    1.5.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                ),
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                            ) {
                                Text(
                                    text = method.name,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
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
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.save_vehicle), fontSize = 18.sp)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.cancel), fontSize = 18.sp)
            }
        }
    )
}

