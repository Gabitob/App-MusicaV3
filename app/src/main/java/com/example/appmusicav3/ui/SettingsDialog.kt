package com.example.appmusicav3.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun SettingsDialog(
    minimumDurationSeconds: Int,
    isMinimumDurationEnabled: Boolean,
    keepScreenOn: Boolean,
    sleepTimerDurationMinutes: Int,
    sleepTimerRemainingMs: Long,
    onMinimumDurationChange: (Int, Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onSleepTimerDurationChange: (Int) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMinimumSeconds by remember(minimumDurationSeconds) {
        mutableStateOf(minimumDurationSeconds.coerceIn(1, 120).toFloat())
    }
    var durationFilterEnabled by remember(isMinimumDurationEnabled) {
        mutableStateOf(isMinimumDurationEnabled)
    }
    var keepScreenOnEnabled by remember(keepScreenOn) { mutableStateOf(keepScreenOn) }
    var selectedSleepTimerMinutes by remember(sleepTimerDurationMinutes) {
        mutableStateOf(sleepTimerDurationMinutes)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MottaShapes.dialog,
        title = { Text("Configurações") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Biblioteca", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                PreferenceSwitch(
                    title = "Filtrar faixas curtas",
                    checked = durationFilterEnabled,
                    onCheckedChange = { durationFilterEnabled = it },
                    testTag = "duration-filter-toggle"
                )
                if (durationFilterEnabled) {
                    Text("Duração mínima: ${selectedMinimumSeconds.roundToInt()} segundos")
                    Slider(
                        value = selectedMinimumSeconds,
                        onValueChange = { selectedMinimumSeconds = it },
                        valueRange = 1f..120f,
                        steps = 118,
                        modifier = Modifier.testTag("minimum-duration-slider")
                    )
                }
                TextButton(onClick = onRescanLibrary, modifier = Modifier.fillMaxWidth()) {
                    Text("Reescanear Biblioteca")
                }

                Divider()
                Text("Sleep timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Duração: $selectedSleepTimerMinutes min")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        TextButton(
                            onClick = {
                                selectedSleepTimerMinutes = minutes
                                onSleepTimerDurationChange(minutes)
                            }
                        ) {
                            Text(
                                text = if (selectedSleepTimerMinutes == minutes) "[$minutes]" else minutes.toString(),
                                fontWeight = if (selectedSleepTimerMinutes == minutes) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                if (sleepTimerRemainingMs > 0) {
                    Text("Timer ativo: ${formatSleepTimer(sleepTimerRemainingMs)} restantes")
                    TextButton(onClick = onCancelSleepTimer, modifier = Modifier.fillMaxWidth()) {
                        Text("Cancelar sleep timer")
                    }
                } else {
                    Button(
                        onClick = { onStartSleepTimer(selectedSleepTimerMinutes) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Iniciar sleep timer") }
                }

                Divider()
                Text("Reprodução", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onOpenEqualizer, modifier = Modifier.fillMaxWidth()) {
                    Text("Equalizador do sistema")
                }
                PreferenceSwitch(
                    title = "Manter Tela Ligada",
                    checked = keepScreenOnEnabled,
                    onCheckedChange = { keepScreenOnEnabled = it },
                    testTag = "keep-screen-on-toggle"
                )

                Divider()
                Text("Aparência", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Clássico MOTTA · Ativo", fontWeight = FontWeight.Medium)
                Text("Novos temas em breve", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onMinimumDurationChange(selectedMinimumSeconds.roundToInt(), durationFilterEnabled)
                    onKeepScreenOnChange(keepScreenOnEnabled)
                    onDismiss()
                }
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun PreferenceSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun formatSleepTimer(remainingMs: Long): String {
    val totalSeconds = (remainingMs + 999L) / 1_000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}