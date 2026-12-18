package com.project.finapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Frequency
import com.project.finapp.domain.UpcomingItem
import com.project.finapp.ui.common.DAY_MONTH
import com.project.finapp.ui.common.freqLabel
import com.project.finapp.ui.common.money

@Composable
fun UpcomingRow(
    u: UpcomingItem,
    color: Color,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sign = if (u.direction == Direction.IN) "+" else "-"
    val date = u.date.format(DAY_MONTH)
    val subtitle = if (u.frequency == Frequency.NONE) {
        date
    } else {
        "Repeats ${freqLabel(u.frequency).lowercase()} · next $date"
    }

    SwipeToDeleteRow(onDelete = onDelete) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                Modifier.padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        u.date.dayOfMonth.toString(),
                        color = color,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        u.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "$sign${money(u.amount)}",
                    color = color,
                    fontWeight = FontWeight.SemiBold
                )
                RowActionsMenu(onEdit = onEdit, onDelete = onDelete)
            }
        }
    }
}