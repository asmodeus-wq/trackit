package com.trackit.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private enum class Destination(val label: String) {
    Home("Home"),
    Projects("Projects"),
    Insights("Insights"),
    Settings("Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackitApp(
    startGoogleSignIn: () -> Unit,
    showBiometricPrompt: (() -> Unit) -> Unit,
    viewModel: TrackitViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf(Destination.Home) }
    var unlocked by remember { mutableStateOf(!state.preferences.biometricEnabled) }

    LaunchedEffect(state.preferences.biometricEnabled) {
        if (state.preferences.biometricEnabled && !unlocked) {
            showBiometricPrompt { unlocked = true }
        }
    }

    if (!unlocked) {
        LockedScreen { showBiometricPrompt { unlocked = true } }
        return
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Trackit", fontWeight = FontWeight.SemiBold) }) },
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = selected == destination,
                        onClick = { selected = destination },
                        icon = {
                            Icon(
                                imageVector = when (destination) {
                                    Destination.Home -> Icons.Rounded.Home
                                    Destination.Projects -> Icons.Rounded.Add
                                    Destination.Insights -> Icons.Rounded.BarChart
                                    Destination.Settings -> Icons.Rounded.Settings
                                },
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { padding ->
        AnimatedContent(selected, label = "screen") { destination ->
            when (destination) {
                Destination.Home -> HomeScreen(state, padding, viewModel::quickAdd)
                Destination.Projects -> ProjectsScreen(state, padding, viewModel::addProject)
                Destination.Insights -> InsightsScreen(state, padding)
                Destination.Settings -> SettingsScreen(
                    state = state,
                    padding = padding,
                    startGoogleSignIn = startGoogleSignIn,
                    setBiometricEnabled = viewModel::setBiometricEnabled,
                    backup = viewModel::backup,
                    restore = viewModel::restore,
                    disconnect = viewModel::disconnectDrive
                )
            }
        }
    }
}

@Composable
private fun LockedScreen(onUnlock: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null)
        Text("Trackit is locked", style = MaterialTheme.typography.headlineMedium)
        Text("Use biometrics to open your private tracking data.")
        Spacer(Modifier.height(16.dp))
        Button(onClick = onUnlock) { Text("Unlock") }
    }
}

@Composable
private fun HomeScreen(
    state: TrackitUiState,
    padding: PaddingValues,
    quickAdd: (Int, String?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Today", style = MaterialTheme.typography.headlineMedium)
                    Text("${state.insights.todayMinutes} minutes logged", style = MaterialTheme.typography.displaySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { quickAdd(15, state.projects.firstOrNull { !it.isArchived }?.id) }) { Text("15 min") }
                        OutlinedButton(onClick = { quickAdd(30, state.projects.firstOrNull { !it.isArchived }?.id) }) { Text("30 min") }
                    }
                }
            }
        }
        item { Text("Recent entries", style = MaterialTheme.typography.titleLarge) }
        if (state.entries.isEmpty()) {
            item { EmptyState("No entries yet", "Start with a tiny 15 minute session.") }
        } else {
            items(state.entries.take(8), key = { it.id }) { entry ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(entry.title, fontWeight = FontWeight.SemiBold)
                        Text("${entry.minutes} min", color = MaterialTheme.colorScheme.primary)
                        if (entry.notes.isNotBlank()) Text(entry.notes)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectsScreen(
    state: TrackitUiState,
    padding: PaddingValues,
    addProject: (String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("New project", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Area") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        addProject(name, area, 0)
                        name = ""
                        area = ""
                    }) { Text("Add project") }
                }
            }
        }
        item { Text("Projects", style = MaterialTheme.typography.titleLarge) }
        if (state.projects.isEmpty()) {
            item { EmptyState("No projects", "Create a project to organize entries.") }
        } else {
            items(state.projects, key = { it.id }) { project ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(project.name, fontWeight = FontWeight.SemiBold)
                        Text(project.area, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightsScreen(state: TrackitUiState, padding: PaddingValues) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Text("Insights", style = MaterialTheme.typography.headlineMedium) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Total", "${state.insights.totalMinutes}m", Modifier.weight(1f))
                MetricCard("Streak", "${state.insights.currentStreak}d", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Average", "${state.insights.averageSessionMinutes}m", Modifier.weight(1f))
                MetricCard("Projects", "${state.insights.activeProjects}", Modifier.weight(1f))
            }
        }
        item {
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pattern read", style = MaterialTheme.typography.titleLarge)
                    Text(state.insights.bestArea?.let { "Your strongest area is $it." } ?: "Log more sessions to reveal your strongest area.")
                    Text("Search and filters are designed into the architecture; wire them to DAO queries as data volume grows.")
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    state: TrackitUiState,
    padding: PaddingValues,
    startGoogleSignIn: () -> Unit,
    setBiometricEnabled: (Boolean) -> Unit,
    backup: (String) -> Unit,
    restore: (String) -> Unit,
    disconnect: () -> Unit
) {
    var email by remember { mutableStateOf(state.preferences.signedInEmail.orEmpty()) }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsCard("Privacy") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Biometric lock")
                    Switch(checked = state.preferences.biometricEnabled, onCheckedChange = setBiometricEnabled)
                }
                Text("Data stays on-device unless you enable Drive backup.")
            }
        }
        item {
            SettingsCard("Google Drive backup") {
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Gmail account") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = startGoogleSignIn) {
                        Icon(Icons.Rounded.CloudSync, contentDescription = null)
                        Text("Authorize")
                    }
                    OutlinedButton(onClick = { backup(email) }) { Text("Backup") }
                    OutlinedButton(onClick = { restore(email) }) { Text("Restore") }
                }
                OutlinedButton(onClick = disconnect) { Text("Disconnect Drive") }
                Text("Last backup: ${state.preferences.lastBackupAt ?: "Never"}")
            }
        }
        item {
            SettingsCard("Notifications and exports") {
                Text("Daily reminders, streak prompts, backup reminders, and progress notifications use WorkManager and notification channels.")
                Text("Local JSON/CSV/PDF export hooks belong in this screen.")
            }
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    ElevatedCard(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable Column.() -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
private fun EmptyState(title: String, body: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Search, contentDescription = null)
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(body)
        }
    }
}
