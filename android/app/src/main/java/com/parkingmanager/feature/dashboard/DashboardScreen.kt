package com.parkingmanager.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.R
import com.parkingmanager.core.ui.components.BigActionButton
import com.parkingmanager.domain.model.ParkingRecord
import com.parkingmanager.domain.model.PaymentMethod
import com.parkingmanager.licensing.entitlement.AppAccessState

@Composable
fun DashboardScreen(
    activeCount: Int,
    graceCount: Int,
    totalCollected: Long,
    graceRecords: List<ParkingRecord>,
    accessState: AppAccessState,
    onScanPlateClick: () -> Unit,
    onAddVehicleClick: () -> Unit,
    onOpenVehicles: () -> Unit,
    onRenewGraceRecord: (Long, Long, PaymentMethod) -> Unit,
    onOpenSubscription: () -> Unit
) {
    val canWrite = accessState == AppAccessState.ACTIVE_TRIAL ||
        accessState == AppAccessState.ACTIVE_SUBSCRIPTION

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!canWrite) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2)),
                    shape = RoundedCornerShape(16.dp),
                    onClick = onOpenSubscription
                ) {
                    Text(
                        text = stringResource(R.string.subscription_expired_readonly),
                        color = Color(0xFFDC2626),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0F172A), Color(0xFF1E3A8A), Color(0xFF2563EB))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Text(
                        text = "कुल संग्रह • ${accessState.name}",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "₹$totalCollected",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroStatBox(
                            count = activeCount,
                            label = stringResource(R.string.dashboard_active_parking),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenVehicles
                        )
                        HeroStatBox(
                            count = graceCount,
                            label = stringResource(R.string.dashboard_grace_period),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenVehicles
                        )
                    }
                }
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
                Text(
                    text = stringResource(R.string.dashboard_expiring_soon),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(graceRecords, key = { it.id }) { record ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBEB)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFD97706)
                            )
                            Column {
                                Text(
                                    text = "पार्किंग #${record.id} • ₹${record.monthlyAmount}",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "समाप्ति: ${record.expiryDate}",
                                    fontSize = 14.sp,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                        if (canWrite) {
                            OutlinedButton(
                                onClick = {
                                    onRenewGraceRecord(record.id, record.monthlyAmount, PaymentMethod.CASH)
                                }
                            ) {
                                Text(stringResource(R.string.renew_parking), fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatBox(
    count: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(
            text = count.toString(),
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp
        )
    }
}
