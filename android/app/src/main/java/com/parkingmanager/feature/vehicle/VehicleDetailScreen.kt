package com.parkingmanager.feature.vehicle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.R
import com.parkingmanager.core.ui.components.BigActionButton
import com.parkingmanager.core.ui.components.StatusBadge
import com.parkingmanager.domain.model.PaymentMethod
import com.parkingmanager.domain.model.PaymentStatus
import com.parkingmanager.domain.model.VehicleWithCurrentParking

@Composable
fun VehicleDetailScreen(
    item: VehicleWithCurrentParking?,
    canWrite: Boolean,
    onRenew: (Long, Long, PaymentMethod) -> Unit,
    onRecordPayment: (Long, Long, PaymentMethod) -> Unit
) {
    if (item == null) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Text("गाड़ी नहीं मिली", fontSize = 18.sp)
        }
        return
    }

    val parking = item.currentParking
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.vehicle.vehicleNumber,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    StatusBadge(
                        text = item.vehicle.vehicleType.name,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (parking != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("स्थिति: ${parking.parkingStatus.name}", fontSize = 17.sp)
                    Text("मासिक शुल्क: ₹${parking.monthlyAmount} (${parking.paymentStatus.name})", fontSize = 17.sp)
                    Text("शुरू तिथि: ${parking.startDate}", fontSize = 16.sp)
                    Text("समाप्ति तिथि: ${parking.expiryDate}", fontSize = 16.sp)
                    Text("ग्रेस अंतिम तिथि: ${parking.graceEndDate}", fontSize = 16.sp)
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
                    containerColor = MaterialTheme.colorScheme.secondary,
                    onClick = { onRecordPayment(parking.id, parking.monthlyAmount, PaymentMethod.UPI) }
                )
            }
        }
    }
}

