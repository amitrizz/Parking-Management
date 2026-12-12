package com.parkingmanager.feature.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.parkingmanager.core.ui.components.StatusBadge
import com.parkingmanager.core.ui.theme.PmColors
import com.parkingmanager.domain.model.Payment
import com.parkingmanager.domain.model.PaymentMethod

@Composable
fun PaymentsScreen(payments: List<Payment>) {
    val total = payments.sumOf { it.amount }
    val cashSum = payments.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amount }
    val upiSum = payments.filter { it.paymentMethod == PaymentMethod.UPI }.sumOf { it.amount }
    val otherSum = payments.filter { it.paymentMethod == PaymentMethod.OTHER }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PmColors.Bg)
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Total Collection KPI Card with Split Bar
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
                border = BorderStroke(1.dp, PmColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(stringResource(R.string.total_collected), fontSize = 13.sp, color = PmColors.Mute, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("₹$total", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = PmColors.Ink)

                    if (total > 0) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(9.dp)),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (cashSum > 0) {
                                Box(Modifier.weight(cashSum.toFloat()).height(10.dp).background(PmColors.Primary))
                            }
                            if (upiSum > 0) {
                                Box(Modifier.weight(upiSum.toFloat()).height(10.dp).background(PmColors.Green))
                            }
                            if (otherSum > 0) {
                                Box(Modifier.weight(otherSum.toFloat()).height(10.dp).background(PmColors.Amber))
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (cashSum > 0) LegendDot("${stringResource(R.string.payment_cash_short)} ₹$cashSum", PmColors.Primary)
                            if (upiSum > 0) LegendDot("UPI ₹$upiSum", PmColors.Green)
                            if (otherSum > 0) LegendDot("${stringResource(R.string.payment_other)} ₹$otherSum", PmColors.Amber)
                        }
                    }
                }
            }
        }

        item {
            Text(stringResource(R.string.nav_payments), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = PmColors.Ink)
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PmColors.Surface),
                border = BorderStroke(1.dp, PmColors.Line),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (payments.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_payments_yet),
                        color = PmColors.Mute,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp)
                    )
                } else {
                    Column {
                        payments.forEachIndexed { idx, payment ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(PmColors.SurfaceAlt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.CurrencyRupee, contentDescription = null, tint = PmColors.Mute)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("₹${payment.amount}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = PmColors.Ink)
                                    Text("${stringResource(R.string.date_label)}: ${payment.paymentDate}", fontSize = 13.sp, color = PmColors.Mute)
                                }
                                StatusBadge(
                                    text = payment.paymentMethod.name,
                                    containerColor = PmColors.GreenBg,
                                    contentColor = PmColors.Green
                                )
                            }
                            if (idx < payments.lastIndex) {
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
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 12.5.sp, color = PmColors.Mute)
    }
}
