package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.project.finapp.security.requestDeviceAuth

@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val activity = LocalContext.current as FragmentActivity
    var message by remember { mutableStateOf("") }

    val unlockNow: () -> Unit = {
        requestDeviceAuth(activity, "Unlock Finance Tracker") { ok ->
            if (ok) {
                onUnlocked()
            } else {
                message = "Not unlocked. Tap Unlock to try again."
            }
        }
    }

    // Show the phone's unlock prompt as soon as the screen appears
    LaunchedEffect(Unit) { unlockNow() }

    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Finance Tracker is locked", style = MaterialTheme.typography.titleMedium)
            Text(
                "Use your fingerprint, face, or phone screen lock",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (message.isNotEmpty()) {
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
            Button(onClick = unlockNow, modifier = Modifier.fillMaxWidth()) {
                Text("Unlock")
            }
        }
    }
}