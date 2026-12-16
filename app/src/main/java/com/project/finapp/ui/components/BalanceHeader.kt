package com.project.finapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.domain.Summary
import com.project.finapp.ui.common.StatPill
import com.project.finapp.ui.common.money
import com.project.finapp.ui.theme.HEADER_GRADIENT

@Composable
fun BalanceHeader(s: Summary) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(HEADER_GRADIENT))
            .padding(24.dp)
    ) {
        Column {
            Text(
                "Available balance",
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(4.dp))
            Text(
                money(s.available),
                color = Color.White,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth()) {
                StatPill("Income", s.income, Color(0xFFA5D6A7), Modifier.weight(1f))
                StatPill("Spent", s.expenses, Color(0xFFEF9A9A), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                StatPill("Saved", s.saved, Color(0xFF90CAF9), Modifier.weight(1f))
                StatPill("Invested", s.invested, Color(0xFFCE93D8), Modifier.weight(1f))
            }
        }
    }
}