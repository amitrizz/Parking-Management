package com.parkingmanager.feature.vehicle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.R
import com.parkingmanager.core.ui.components.BigActionButton
import com.parkingmanager.core.ui.components.StatusBadge
import com.parkingmanager.core.ui.theme.PmColors
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.PaymentMethod
import com.parkingmanager.domain.model.PaymentStatus
import com.parkingmanager.domain.model.VehicleWithCurrentParking

@Composable
fun VehicleDetailScreen(
    item: VehicleWithCurrentParking?,
    canWrite: Boolean,
    onRenew: (Long, Long, PaymentMethod) -> Unit,
    onRecordPayment: (Long, Long, PaymentMethod) -> Unit,
    onEditVehicleNumber: (String) -> Unit = {}
) {
    if (item == null) {
        Column(modifier = Modifier.fillMaxSize().background(PmColors.Bg).padding(20.dp)) {
            Text(stringResource(R.string.vehicle_not_found), fontSize = 16.sp, color = PmColors.Mute)
        }
        return
    }

    var showEditDialog by remember { mutableStateOf(false) }
    val parking = item.currentParking

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PmColors.Bg)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // IND-style Number Plate Header + Edit Button + Status Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(2.dp, PmColors.Ink, RoundedCornerShape(8.dp))
                        .background(Color.White),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1D4FD7))
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text("IND", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = item.vehicle.vehicleNumber,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = Color(0xFF111111),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                if (canWrite) {
                    IconButton(onClick = { showEditDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.edit_vehicle_number),
                            tint = PmColors.Primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            if (parking != null) {
                val (bg, fg, lbl) = when (parking.parkingStatus) {
                    ParkingStatus.ACTIVE -> Triple(PmColors.GreenBg, PmColors.Green, stringResource(R.string.filter_active))
                    ParkingStatus.EXPIRED -> Triple(PmColors.AmberBg, PmColors.Amber, stringResource(R.string.filter_grace))
                    ParkingStatus.INACTIVE -> Triple(PmColors.RedBg, PmColors.Red, stringResource(R.string.filter_inactive))
                }
                StatusBadge(text = lbl, containerColor = bg, contentColor = fg)
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
            border = BorderStroke(1.dp, PmColors.Line),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    DetailCell(stringResource(R.string.type_label), item.vehicle.vehicleType.name, Modifier.weight(1f))
                    DetailCell(stringResource(R.string.monthly_fee), "₹${parking?.monthlyAmount ?: 0}", Modifier.weight(1f))
                }
                if (parking != null) {
                    Row(Modifier.fillMaxWidth()) {
                        DetailCell(stringResource(R.string.expiry_date_label), parking.expiryDate.toString(), Modifier.weight(1f))
                        DetailCell(
                            label = stringResource(R.string.nav_payments),
                            value = if (parking.paymentStatus == PaymentStatus.PAID) stringResource(R.string.payment_paid) else stringResource(R.string.payment_pending),
                            modifier = Modifier.weight(1f),
                            valueColor = if (parking.paymentStatus == PaymentStatus.PAID) PmColors.Green else PmColors.Red
                        )
                    }
                    Text("${stringResource(R.string.start_label)}: ${parking.startDate} · ${stringResource(R.string.grace_end_label)}: ${parking.graceEndDate}", fontSize = 13.sp, color = PmColors.Mute)
                }
            }
        }

        if (canWrite && parking != null) {
            BigActionButton(
                text = stringResource(R.string.renew_parking),
                icon = Icons.Default.Refresh,
                onClick = { onRenew(parking.id, parking.monthlyAmount, PaymentMethod.CASH) }
            )
            if (parking.paymentStatus == PaymentStatus.PENDING) {
                BigActionButton(
                    text = stringResource(R.string.payment_record),
                    icon = Icons.Default.Payments,
                    containerColor = PmColors.Green,
                    onClick = { onRecordPayment(parking.id, parking.monthlyAmount, PaymentMethod.UPI) }
                )
            }
        }
    }

    if (showEditDialog) {
        var editedNumber by remember(item.vehicle.vehicleNumber) {
            mutableStateOf(item.vehicle.vehicleNumber)
        }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = PmColors.Surface,
            title = {
                Text(
                    text = stringResource(R.string.update_vehicle_number),
                    fontWeight = FontWeight.Bold,
                    color = PmColors.Ink
                )
            },
            text = {
                OutlinedTextField(
                    value = editedNumber,
                    onValueChange = { editedNumber = it.uppercase() },
                    label = { Text(stringResource(R.string.vehicle_number)) },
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
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editedNumber.isNotBlank()) {
                            onEditVehicleNumber(editedNumber)
                            showEditDialog = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 46.dp)
                ) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showEditDialog = false },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PmColors.Line),
                    modifier = Modifier.heightIn(min = 46.dp)
                ) {
                    Text(stringResource(R.string.cancel), color = PmColors.Ink)
                }
            }
        )
    }
}

@Composable
private fun DetailCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = PmColors.Ink
) {
    Column(modifier = modifier) {
        Text(label, fontSize = 12.5.sp, color = PmColors.Mute)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}
