package com.parkingmanager.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.R
import com.parkingmanager.core.ui.components.BigActionButton
import com.parkingmanager.domain.model.ParkingRecord
import com.parkingmanager.licensing.entitlement.AppAccessState

@Composable
fun DashboardScreen(
    activeCount: Int,
    graceCount: Int,
    graceRecords: List<ParkingRecord>,
    accessState: AppAccessState,
    onScanPlateClick: () -> Unit,
    onAddVehicleClick: () -> Unit,
    onOpenSubscription: () -> Unit
) {
    val canWrite = accessState == AppAccessState.ACTIVE_TRIAL ||
        accessState == AppAccessState.ACTIVE_SUBSCRIPTION

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!canWrite) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    onClick = onOpenSubscription
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.subscription_expired_readonly),
                            color = Color(0xFFB71C1C),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryCard(
                    title = stringResource(R.string.dashboard_active_parking),
                    count = activeCount,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = stringResource(R.string.dashboard_grace_period),
                    count = graceCount,
                    containerColor = Color(0xFFFFF3E0),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            BigActionButton(
                text = stringResource(R.string.dashboard_scan_plate),
                icon = Icons.Default.CameraAlt,
                onClick = onScanPlateClick,
                enabled = canWrite
            )
        }

        item {
            BigActionButton(
                text = stringResource(R.string.dashboard_add_vehicle),
                icon = Icons.Default.AddCircle,
                onClick = onAddVehicleClick,
                enabled = canWrite,
                containerColor = MaterialTheme.colorScheme.secondary
            )
        }

        if (graceRecords.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.dashboard_expiring_soon),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(graceRecords, key = { it.id }) { record ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFE65100)
                        )
                        Column {
                            Text(
                                text = "पार्किंग #${record.id} • ₹${record.monthlyAmount}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "समाप्ति: ${record.expiryDate} | ग्रेस अंतिम तिथि: ${record.graceEndDate}",
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    count: Int,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = count.toString(), fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

