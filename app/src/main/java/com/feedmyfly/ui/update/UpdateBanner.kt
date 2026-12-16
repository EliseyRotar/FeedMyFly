package com.feedmyfly.ui.update

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.feedmyfly.R
import com.feedmyfly.update.UpdateState

/**
 * A card at the top of the home screen. It never blocks play: the fly keeps living
 * behind it and "Not now" makes it go away for that version.
 */
@Composable
fun UpdateBanner(
    state: UpdateState,
    onUpdate: () -> Unit,
    onDismiss: () -> Unit,
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = state !is UpdateState.Idle,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier,
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (state) {
                    is UpdateState.Available -> {
                        Text(
                            stringResource(R.string.update_available_title, state.manifest.versionName),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            state.manifest.notes.ifBlank { stringResource(R.string.update_available_body) },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Actions(
                            confirm = stringResource(R.string.update_action),
                            onConfirm = onUpdate,
                            onDismiss = onDismiss,
                        )
                    }

                    is UpdateState.Downloading -> {
                        Text(
                            stringResource(R.string.update_downloading),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        val progress = state.progress
                        if (progress == null) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        } else {
                            LinearProgressIndicator({ progress }, Modifier.fillMaxWidth())
                        }
                    }

                    is UpdateState.ReadyToInstall -> {
                        Text(
                            stringResource(R.string.update_ready_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(R.string.update_ready_body),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Actions(
                            confirm = stringResource(R.string.update_install),
                            onConfirm = onUpdate,
                            onDismiss = onDismiss,
                        )
                    }

                    is UpdateState.NeedsPermission -> {
                        Text(
                            stringResource(R.string.update_permission_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(R.string.update_permission_body),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Actions(
                            confirm = stringResource(R.string.update_permission_action),
                            onConfirm = onGrantPermission,
                            onDismiss = onDismiss,
                        )
                    }

                    is UpdateState.Failed -> {
                        Text(
                            stringResource(R.string.update_failed_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(R.string.update_failed_body),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Actions(
                            confirm = stringResource(R.string.update_retry),
                            onConfirm = onUpdate,
                            onDismiss = onDismiss,
                        )
                    }

                    UpdateState.Idle -> Unit
                }
            }
        }
    }
}

@Composable
private fun Actions(confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onDismiss) { Text(stringResource(R.string.update_later)) }
        TextButton(onConfirm) { Text(confirm) }
    }
}
