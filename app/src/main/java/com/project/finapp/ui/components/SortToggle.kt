package com.project.finapp.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

// One icon that flips a date-ordered list between ascending and descending
@Composable
fun SortToggle(descending: Boolean, onToggle: () -> Unit) {
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (descending) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
            contentDescription = if (descending) {
                "Sorted by date, descending. Tap for ascending"
            } else {
                "Sorted by date, ascending. Tap for descending"
            },
            tint = MaterialTheme.colorScheme.primary
        )
    }
}