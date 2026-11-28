package com.parkingmanager.feature.payment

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
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.core.ui.components.StatusBadge
import com.parkingmanager.domain.model.Payment

@Composable
fun PaymentsScreen(payments: List<Payment>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(payments, key = { it.id }) { payment ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "₹${payment.amount}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        StatusBadge(
                            text = payment.paymentMethod.name,
                            containerColor = Color(0xFFE8F5E9),
                            contentColor = Color(0xFF1B5E20)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("पार्किंग #${payment.parkingId} • दिनांक: ${payment.paymentDate}", fontSize = 16.sp)
                    payment.notes?.let {
                        if (it.isNotBlank()) Text(it, fontSize = 15.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}

