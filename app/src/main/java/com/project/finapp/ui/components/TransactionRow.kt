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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Frequency
import com.project.finapp.data.model.TransactionType
import com.project.finapp.domain.Occurrence
import com.project.finapp.ui.common.DAY_MONTH
import com.project.finapp.ui.common.accent
import com.project.finapp.ui.common.freqLabel
import com.project.finapp.ui.common.money

@Composable
fun TransactionRow(
    occ: Occurrence,
    type: TransactionType,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val t = occ.source
    val color = type.accent()
    val sign = if (type.direction == Direction.IN) "+" else "-"
    val subtitle = buildList {
        add(type.name)
        add(occ.date.format(DAY_MONTH))
        if (t.frequency != Frequency.NONE) add(freqLabel(t.frequency).lowercase() + " repeat")
        if (t.note.isNotBlank()) add(t.note)
        if (t.balanceExcluded) add("history, not in balance")
    }.joinToString(" · ")

    SwipeToDeleteRow(onDelete = onDelete) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .width(4.dp)
                        .height(44.dp)
                        .background(color, RoundedCornerShape(2.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        t.category,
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
                    "$sign${money(t.amount)}",
                    color = color,
                    fontWeight = FontWeight.SemiBold
                )
                RowActionsMenu(onEdit = onEdit, onDelete = onDelete)
            }
        }
    }
}