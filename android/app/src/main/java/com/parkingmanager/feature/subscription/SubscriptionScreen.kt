package com.parkingmanager.feature.subscription

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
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
import com.parkingmanager.licensing.entitlement.AppAccessState

@Composable
fun SubscriptionScreen(
    accessState: AppAccessState,
    subscriptionEndDate: String?,
    pendingOrderId: String?,
    onBuySubscription: () -> Unit,
    onVerifyPayment: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = stringResource(R.string.dashboard_subscription_banner),
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${stringResource(R.string.status_label)}: ${accessState.name}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!subscriptionEndDate.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${stringResource(R.string.end_date_label)}: $subscriptionEndDate",
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        BigActionButton(
            text = stringResource(R.string.buy_30_days),
            icon = Icons.Default.CheckCircle,
            onClick = onBuySubscription
        )

        if (pendingOrderId != null) {
            BigActionButton(
                text = stringResource(R.string.verify_payment),
                icon = Icons.Default.Verified,
                containerColor = MaterialTheme.colorScheme.secondary,
                onClick = onVerifyPayment
            )
        }
    }
}
