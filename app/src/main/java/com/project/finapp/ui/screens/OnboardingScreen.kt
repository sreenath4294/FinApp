package com.project.finapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.project.finapp.config.DEFAULT_CATEGORIES
import com.project.finapp.data.model.Category
import com.project.finapp.data.model.GENDER_OPTIONS
import com.project.finapp.data.model.Profile
import com.project.finapp.data.model.TransactionType
import com.project.finapp.security.phoneHasScreenLock
import com.project.finapp.security.requestDeviceAuth

@Composable
fun OnboardingScreen(onComplete: (Profile, List<Category>, Boolean) -> Unit) {
    var step by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var categories by remember { mutableStateOf(DEFAULT_CATEGORIES) }
    val profile = Profile(name.trim(), gender)

    when (step) {
        0 -> ProfileStep(
            name = name,
            onNameChange = { name = it },
            gender = gender,
            onGenderChange = { gender = it },
            onNext = { step = 1 }
        )
        1 -> CategoriesStep(
            initial = categories,
            onBack = { step = 0 },
            onSkip = {
                categories = DEFAULT_CATEGORIES
                step = 2
            },
            onNext = { picked ->
                categories = picked
                step = 2
            }
        )
        else -> AppLockStep(
            onBack = { step = 1 },
            onSkip = { onComplete(profile, categories, false) },
            onFinish = { lock -> onComplete(profile, categories, lock) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileStep(
    name: String,
    onNameChange: (String) -> Unit,
    gender: String,
    onGenderChange: (String) -> Unit,
    onNext: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            "Welcome to Finance Tracker",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Let's set up your profile. It's stored only on this device.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("Your name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            "Gender (optional)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GENDER_OPTIONS.forEach { g ->
                FilterChip(
                    selected = gender == g,
                    onClick = { onGenderChange(if (gender == g) "" else g) },
                    label = { Text(g) }
                )
            }
        }

        Spacer(Modifier.weight(1f))
        Text(
            "Step 1 of 3",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = onNext,
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Next")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoriesStep(
    initial: List<Category>,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onNext: (List<Category>) -> Unit
) {
    val all = remember {
        mutableStateListOf<Category>().apply { addAll((DEFAULT_CATEGORIES + initial).distinct()) }
    }
    val chosen = remember {
        mutableStateListOf<Category>().apply { addAll(initial) }
    }
    val drafts = remember { mutableStateMapOf<String, String>() }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Set up categories",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Tap to select the categories you want. They appear as suggestions when you add entries. You can change them later in Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TransactionType.DEFAULTS.filter { it.id != TransactionType.CARD_PAYMENT }.forEach { type ->
                Text(
                    type.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    all.filter { it.typeId == type.id }.forEach { c ->
                        val on = c in chosen
                        FilterChip(
                            selected = on,
                            onClick = { if (on) chosen.remove(c) else chosen.add(c) },
                            label = { Text(c.name) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = drafts[type.id].orEmpty(),
                        onValueChange = { drafts[type.id] = it },
                        label = { Text("Add your own") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val newName = drafts[type.id].orEmpty().trim()
                        if (newName.isNotBlank()) {
                            val c = Category(newName, type.id)
                            if (all.none { it.typeId == type.id && it.name.equals(newName, true) }) {
                                all.add(c)
                            }
                            if (chosen.none { it.typeId == type.id && it.name.equals(newName, true) }) {
                                chosen.add(c)
                            }
                            drafts[type.id] = ""
                        }
                    }) {
                        Text("Add")
                    }
                }
            }
        }

        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Step 2 of 3",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = { onNext(chosen.toList()) }, modifier = Modifier.fillMaxWidth()) {
                Text("Next")
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack) { Text("Back") }
                TextButton(onClick = onSkip) { Text("Skip, use defaults") }
            }
        }
    }
}

@Composable
private fun AppLockStep(
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onFinish: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val activity = context as FragmentActivity
    val hasLock = remember { phoneHasScreenLock(context) }
    var enable by remember { mutableStateOf(hasLock) }
    var message by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            "Protect your data",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            "Lock the app with your phone's fingerprint, face, or screen lock, so it asks each time you open it. You can change this later in Settings.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (hasLock) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Use app lock",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (enable) "On" else "Off",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enable,
                    onCheckedChange = {
                        enable = it
                        message = ""
                    }
                )
            }
        } else {
            Text(
                "This phone has no screen lock. Set a PIN, pattern, or fingerprint in your phone's settings to use app lock. You can turn it on later in Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (message.isNotEmpty()) {
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.weight(1f))
        Text(
            "Step 3 of 3",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = {
                if (enable && hasLock) {
                    // Confirm the lock works before saving it
                    requestDeviceAuth(activity, "Confirm to turn on app lock") { ok ->
                        if (ok) {
                            onFinish(true)
                        } else {
                            message = "Confirmation cancelled. Tap Finish to try again, or turn the switch off."
                        }
                    }
                } else {
                    onFinish(false)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Finish")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("Back") }
            TextButton(onClick = onSkip) { Text("Skip for now") }
        }
    }
}