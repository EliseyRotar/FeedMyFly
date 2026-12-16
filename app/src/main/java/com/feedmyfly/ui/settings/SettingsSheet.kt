package com.feedmyfly.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.feedmyfly.BuildConfig
import com.feedmyfly.FlyViewModel
import com.feedmyfly.Language
import com.feedmyfly.R
import com.feedmyfly.update.UpdateViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    viewModel: FlyViewModel,
    onDismiss: () -> Unit,
    updateViewModel: UpdateViewModel = viewModel(),
) {
    val sheetState = rememberModalBottomSheetState()
    var sound by remember { mutableStateOf(viewModel.soundEnabled) }
    var motion by remember { mutableStateOf(viewModel.reduceMotion) }
    var debug by remember { mutableStateOf(viewModel.showDebug) }
    var language by remember { mutableStateOf(Language.current()) }
    var confirmForget by remember { mutableStateOf(false) }
    var autoUpdate by remember { mutableStateOf(updateViewModel.autoUpdate) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(14.dp))

            Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                listOf(
                    Language.SYSTEM to R.string.lang_system,
                    "en" to R.string.lang_en,
                    "it" to R.string.lang_it,
                ).forEach { (tag, label) ->
                    FilterChip(
                        selected = language == tag,
                        onClick = { language = tag; Language.set(tag) },
                        label = { Text(stringResource(label)) },
                    )
                }
            }

            Toggle(stringResource(R.string.settings_sound), sound) { sound = it; viewModel.soundEnabled = it }
            Toggle(stringResource(R.string.settings_reduce_motion), motion) { motion = it; viewModel.reduceMotion = it }
            Toggle(stringResource(R.string.settings_debug), debug) { debug = it; viewModel.showDebug = it }
            // The Play Store build has no updater of its own, so the switch would lie.
            if (BuildConfig.SELF_UPDATE) {
                Toggle(stringResource(R.string.settings_auto_update), autoUpdate) {
                    autoUpdate = it
                    updateViewModel.autoUpdate = it
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { confirmForget = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.memory_reset))
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (confirmForget) {
        AlertDialog(
            onDismissRequest = { confirmForget = false },
            title = { Text(stringResource(R.string.confirm_forget)) },
            text = { Text(stringResource(R.string.memory_hint)) },
            confirmButton = {
                TextButton(onClick = { viewModel.resetMemories(); confirmForget = false }) {
                    Text(stringResource(R.string.confirm_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmForget = false }) { Text(stringResource(R.string.confirm_no)) }
            },
        )
    }
}

@Composable
private fun Toggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
