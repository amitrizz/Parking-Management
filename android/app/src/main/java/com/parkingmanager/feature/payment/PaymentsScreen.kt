package com.parkingmanager.feature.payment

import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parkingmanager.core.ui.components.StatusBadge
import com.parkingmanager.domain.model.Payment

@Composable
fun PaymentsScreen(payments: List<Payment>) {
    val total = payments.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF047857), Color(0xFF059669))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Text("कुल संग्रह", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("₹$total", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        items(payments, key = { it.id }) { payment ->
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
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
                            containerColor = Color(0xFFECFDF5),
                            contentColor = Color(0xFF047857)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("पार्किंग #${payment.parkingId} • दिनांक: ${payment.paymentDate}", fontSize = 15.sp)
                    payment.notes?.let {
                        if (it.isNotBlank()) Text(it, fontSize = 14.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}
