package com.parkingmanager.feature.dashboard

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.R
import com.parkingmanager.core.ui.components.StatusBadge
import com.parkingmanager.core.ui.theme.PmColors
import com.parkingmanager.domain.model.ActivityLog
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.PaymentMethod
import com.parkingmanager.domain.model.VehicleWithCurrentParking
import com.parkingmanager.licensing.entitlement.AppAccessState
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun DashboardScreen(
    vehiclesWithParking: List<VehicleWithCurrentParking>,
    recentLogs: List<ActivityLog>,
    accessState: AppAccessState,
    subscriptionEndDate: String? = null,
    onScanPlateClick: () -> Unit,
    onAddVehicleClick: () -> Unit,
    onOpenVehicles: () -> Unit,
    onOpenPayments: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onRenewRecord: (Long, Long, PaymentMethod) -> Unit,
    onOpenSubscription: () -> Unit
) {
    val canWrite = accessState == AppAccessState.ACTIVE_TRIAL ||
        accessState == AppAccessState.ACTIVE_SUBSCRIPTION
    val today = LocalDate.now()

    val activeCount = vehiclesWithParking.count { it.currentParking?.parkingStatus == ParkingStatus.ACTIVE }
    val expiringSoonCount = vehiclesWithParking.count { item ->
        val p = item.currentParking ?: return@count false
        val daysLeft = ChronoUnit.DAYS.between(today, p.expiryDate)
        p.parkingStatus == ParkingStatus.ACTIVE && daysLeft in 0..7
    }
    val graceCount = vehiclesWithParking.count { it.currentParking?.parkingStatus == ParkingStatus.EXPIRED }

    val attentionList = vehiclesWithParking
        .filter { item ->
            val p = item.currentParking ?: return@filter false
            val daysLeft = ChronoUnit.DAYS.between(today, p.expiryDate)
            p.parkingStatus == ParkingStatus.EXPIRED || daysLeft <= 7
        }
        .sortedBy { it.currentParking?.expiryDate }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PmColors.Bg)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Subscription / Plan Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
                border = BorderStroke(1.dp, PmColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (!canWrite) {
                        Text(
                            text = stringResource(R.string.subscription_expired_readonly),
                            color = PmColors.Red,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (canWrite) PmColors.PrimaryBg else PmColors.RedBg)
                            .clickable(onClick = onOpenSubscription)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = if (canWrite) PmColors.Primary else PmColors.Red,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val validText = if (!subscriptionEndDate.isNullOrBlank()) {
                            " · ${stringResource(R.string.valid_till)} $subscriptionEndDate"
                        } else ""
                        Text(
                            text = "${accessState.name}$validText",
                            color = if (canWrite) PmColors.Primary else PmColors.Red,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = if (canWrite) PmColors.Primary else PmColors.Red,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 3 Metric Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    count = activeCount,
                    label = stringResource(R.string.dashboard_active_parking),
                    dotColor = PmColors.Green,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenVehicles
                )
                MetricTile(
                    count = expiringSoonCount,
                    label = stringResource(R.string.expiring_7_days),
                    dotColor = PmColors.Amber,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenVehicles
                )
                MetricTile(
                    count = graceCount,
                    label = stringResource(R.string.dashboard_grace_period),
                    dotColor = PmColors.Red,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenVehicles
                )
            }
        }

        // Quick Actions (4 columns)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.quick_actions),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = PmColors.Ink
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Default.CameraAlt,
                    label = stringResource(R.string.nav_scan),
                    primary = true,
                    enabled = canWrite,
                    onClick = onScanPlateClick,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Default.Add,
                    label = stringResource(R.string.dashboard_add_vehicle),
                    primary = false,
                    enabled = canWrite,
                    onClick = onAddVehicleClick,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Default.CurrencyRupee,
                    label = stringResource(R.string.nav_payments),
                    primary = false,
                    enabled = true,
                    onClick = onOpenPayments,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Default.Backup,
                    label = stringResource(R.string.nav_backup),
                    primary = false,
                    enabled = true,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Needs Attention Section
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.needs_attention),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PmColors.Ink
                )
                if (attentionList.isNotEmpty()) {
                    StatusBadge(
                        text = "${attentionList.size}",
                        containerColor = PmColors.RedBg,
                        contentColor = PmColors.Red
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
                border = BorderStroke(1.dp, PmColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (attentionList.isEmpty()) {
                    Text(
                        text = stringResource(R.string.all_up_to_date),
                        color = PmColors.Mute,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                } else {
                    Column {
                        attentionList.take(5).forEachIndexed { idx, item ->
                            val p = item.currentParking!!
                            val daysLeft = ChronoUnit.DAYS.between(today, p.expiryDate)
                            val dueLabel = when {
                                daysLeft > 0 -> stringResource(R.string.expires_in_days, daysLeft)
                                daysLeft == 0L -> stringResource(R.string.expires_today)
                                else -> stringResource(R.string.ended_days_ago, -daysLeft)
                            }
                            val subColor = if (p.parkingStatus == ParkingStatus.INACTIVE) PmColors.Red else PmColors.Amber
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(PmColors.SurfaceAlt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = PmColors.Mute)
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
                                        text = dueLabel,
                                        fontSize = 13.sp,
                                        color = subColor,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (canWrite) {
                                    Button(
                                        onClick = { onRenewRecord(p.id, p.monthlyAmount, PaymentMethod.CASH) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PmColors.Primary),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(stringResource(R.string.renew_short), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            if (idx < attentionList.take(5).lastIndex) {
                                HorizontalDivider(color = PmColors.Line)
                            }
                        }
                    }
                }
            }
        }

        // Recent Activity
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.recent_activity),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PmColors.Ink
                )
                TextButton(onClick = onOpenHistory) {
                    Text(stringResource(R.string.see_all), color = PmColors.Primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
                border = BorderStroke(1.dp, PmColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (recentLogs.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_activity_yet),
                        color = PmColors.Mute,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(22.dp)
                    )
                } else {
                    Column {
                        recentLogs.take(3).forEachIndexed { idx, log ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenHistory)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(PmColors.SurfaceAlt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.History,
                                        contentDescription = null,
                                        tint = PmColors.Mute,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = log.description,
                                    fontSize = 13.5.sp,
                                    color = PmColors.Ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (idx < recentLogs.take(3).lastIndex) {
                                HorizontalDivider(color = PmColors.Line)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    count: Int,
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = PmColors.Surface,
        border = BorderStroke(1.dp, PmColors.Line),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = count.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = PmColors.Ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    color = PmColors.Mute,
                    maxLines = 2,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    primary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (primary) PmColors.Primary else PmColors.Surface,
            border = BorderStroke(1.dp, if (primary) PmColors.Primary else PmColors.Line),
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (primary) Color.White else PmColors.Primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = PmColors.Ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
