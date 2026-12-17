package com.project.finapp.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.TransactionType
import com.project.finapp.ui.common.accent

private val DEFAULT_IDS = TransactionType.DEFAULTS.map { it.id }.toSet()

@Composable
fun TypesScreen(
    types: List<TransactionType>,
    usedTypeIds: Set<String>,
    onAdd: (String, Direction, Boolean) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TransactionType?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            Text(
                "Transaction types",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            "Money in adds to your balance. Money out subtracts from it. Default types can't be removed, and types used by entries can't be removed until those entries are deleted.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(types, key = { it.id }) { t ->
                TypeRow(
                    t = t,
                    isDefault = t.id in DEFAULT_IDS,
                    inUse = t.id in usedTypeIds,
                    onDelete = { pendingDelete = t }
                )
            }
        }

        Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Add transaction type")
        }
    }

    if (showAdd) {
        AddTypeDialog(
            onDismiss = { showAdd = false },
            onSave = { name, direction, counts ->
                onAdd(name, direction, counts)
                showAdd = false
            }
        )
    }

    pendingDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Delete type?", fontWeight = FontWeight.Bold) },
            text = { Text("\"${t.name}\" and its categories will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(t.id)
                    pendingDelete = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TypeRow(
    t: TransactionType,
    isDefault: Boolean,
    inUse: Boolean,
    onDelete: () -> Unit
) {
    val effect = buildString {
        append(if (t.direction == Direction.IN) "Money in · adds to balance" else "Money out · subtracts from balance")
        if (t.countsInNetWorth) append("\nCounts toward net worth")
    }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(t.accent()))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    t.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    effect,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when {
                isDefault -> Text(
                    "Default",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                inUse -> Text(
                    "In use",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                else -> IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete type",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTypeDialog(
    onDismiss: () -> Unit,
    onSave: (String, Direction, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf(Direction.OUT) }
    var counts by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("New transaction type", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (e.g. Loan, Gift, Gold)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Effect on balance",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = direction == Direction.IN,
                        onClick = { direction = Direction.IN },
                        label = { Text("Money in") }
                    )
                    FilterChip(
                        selected = direction == Direction.OUT,
                        onClick = { direction = Direction.OUT },
                        label = { Text("Money out") }
                    )
                }
                if (direction == Direction.OUT) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = counts, onCheckedChange = { counts = it })
                        Text(
                            "Counts toward net worth (like savings or investments)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(name, direction, counts && direction == Direction.OUT) }
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}