package com.feedmyfly.ui.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.feedmyfly.FlyViewModel
import com.feedmyfly.R
import com.feedmyfly.game.FlyState

@Composable
fun AboutScreen(viewModel: FlyViewModel, state: FlyState, onBack: () -> Unit) {
    val c = viewModel.connectome
    val cellTypes = c.neurons.map { it.cellType }.distinct().size

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(stringResource(R.string.about_title), style = MaterialTheme.typography.headlineSmall)
        }
        LazyColumn(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Section(stringResource(R.string.about_stats, c.neurons.size, c.synapses.size, cellTypes)) {
                    Text(stringResource(R.string.about_intro), style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                Section(stringResource(R.string.about_model)) {
                    Text(stringResource(R.string.about_model_text), style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                Section(stringResource(R.string.about_learning)) {
                    Text(stringResource(R.string.about_learning_text), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.memory_title), style = MaterialTheme.typography.titleMedium)
                    state.learnedOdors.toList().sortedByDescending { it.second }.forEach { (g, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text(g, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                stringResource(
                                    when {
                                        v > 0.03f -> R.string.memory_likes
                                        v < -0.01f -> R.string.memory_dislikes
                                        else -> R.string.memory_neutral
                                    }
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            if (viewModel.showDebug) {
                item {
                    Section(stringResource(R.string.about_debug)) {
                        Mono("MN9 (MOTOR_FEED)      %.3f".format(state.motorFeed))
                        Mono("DNp01 left            %.3f".format(state.motorEscapeLeft))
                        Mono("DNp01 right           %.3f".format(state.motorEscapeRight))
                        Mono("DNg11 (MOTOR_GROOM)   %.3f".format(state.motorGroom))
                        Mono("PAM mean              %.3f".format(state.pamMean))
                        Mono("PPL1 mean             %.3f".format(state.ppl1Mean))
                        Mono("MB valence            %+.3f".format(state.valence))
                        Mono("tick                  %d".format(state.tick))
                    }
                }
            }
            item {
                Section(stringResource(R.string.about_citations)) {
                    Text(stringResource(R.string.citation_dorkenwald), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.citation_schlegel), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.citation_shiu), style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                Section(stringResource(R.string.about_license)) {
                    Text(c.license, style = MaterialTheme.typography.bodyMedium)
                }
            }
            item {
                Text(
                    stringResource(R.string.about_neurons),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            items(c.neurons) { n ->
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
                        Text("${n.cellType} · ${n.side}", style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold)
                        Mono("${n.id}  ${n.role.name}${if (n.transmitter.isEmpty()) "" else "  " + n.transmitter}")
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun Mono(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
