@file:OptIn(ExperimentalMaterial3Api::class)

package com.creatordesk.app.ui.settings

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.creatordesk.app.BuildConfig
import com.creatordesk.app.data.AppSettings
import com.creatordesk.app.data.SettingsStore
import com.creatordesk.app.data.ThemeMode
import com.creatordesk.app.ui.AppNav
import com.creatordesk.app.ui.AppViewModelProvider
import com.creatordesk.app.ui.components.EditorTopBar
import com.creatordesk.app.ui.components.SettingsCard
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(private val store: SettingsStore) : ViewModel() {
    val settings: StateFlow<AppSettings> = store.state

    fun setTheme(mode: ThemeMode) = store.update { it.copy(themeMode = mode) }
    fun setDynamicColor(enabled: Boolean) = store.update { it.copy(dynamicColor = enabled) }
    fun changeGoal(delta: Int) = store.update { it.copy(weeklyGoal = (it.weeklyGoal + delta).coerceIn(1, 21)) }
}

@Composable
fun SettingsScreen(
    nav: AppNav,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Scaffold(topBar = { EditorTopBar(title = "Settings", onBack = nav::back) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            SettingsCard("Appearance") {
                Text("Theme", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                        ) { Text(mode.label) }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Match my wallpaper", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Use colors from your wallpaper instead of the Creator Desk palette",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = settings.dynamicColor, onCheckedChange = viewModel::setDynamicColor)
                    }
                }
            }

            SettingsCard("Goals") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Weekly posting goal", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Tracked on your dashboard",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalIconButton(onClick = { viewModel.changeGoal(-1) }, enabled = settings.weeklyGoal > 1) {
                        Icon(Icons.Filled.Remove, contentDescription = "Lower goal")
                    }
                    Text(
                        "${settings.weeklyGoal}",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(44.dp),
                    )
                    FilledTonalIconButton(onClick = { viewModel.changeGoal(1) }, enabled = settings.weeklyGoal < 21) {
                        Icon(Icons.Filled.Add, contentDescription = "Raise goal")
                    }
                }
            }

            SettingsCard("Your data") {
                Text(
                    "Everything you create in Creator Desk is stored only on this device. There's no account and nothing is uploaded.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Text(
                "Creator Desk ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
