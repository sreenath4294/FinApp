package com.project.finapp.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.TxType
import com.project.finapp.ui.common.typeLabel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterRow(selected: TxType?, onSelect: (TxType?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text("All") }
        )
        TxType.entries.forEach { t ->
            FilterChip(
                selected = selected == t,
                onClick = { onSelect(if (selected == t) null else t) },
                label = { Text(typeLabel(t)) }
            )
        }
    }
}