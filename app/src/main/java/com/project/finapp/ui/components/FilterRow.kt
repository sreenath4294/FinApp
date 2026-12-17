package com.project.finapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.TransactionType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterRow(
    types: List<TransactionType>,
    selected: String?,
    onSelect: (String?) -> Unit
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text("All") }
        )
        types.forEach { t ->
            FilterChip(
                selected = selected == t.id,
                onClick = { onSelect(if (selected == t.id) null else t.id) },
                label = { Text(t.name) }
            )
        }
    }
}