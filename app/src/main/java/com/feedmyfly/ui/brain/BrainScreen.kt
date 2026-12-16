package com.feedmyfly.ui.brain

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feedmyfly.FlyViewModel
import com.feedmyfly.R
import com.feedmyfly.brain.Circuit
import com.feedmyfly.brain.Connectome
import com.feedmyfly.brain.Role
import com.feedmyfly.game.FlyState
import kotlin.math.hypot

/**
 * Live map of the brain. The layout is a pure function of the data: four bands
 * (feeding, escape, reward, grooming, then learning), sensors on the left,
 * interneurons in the middle, motor and dopamine neurons on the right. A neuron
 * that belongs to more than one circuit is drawn once, in its first band.
 */
@Composable
fun BrainScreen(viewModel: FlyViewModel, state: FlyState, onBack: () -> Unit) {
    val connectome = viewModel.connectome
    val layout = remember(connectome) { BrainLayout(connectome) }
    val selected by viewModel.selectedNeuron.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(layout) {
                    detectTapGestures { p ->
                        viewModel.selectNeuron(layout.hitTest(p, size.width.toFloat(), size.height.toFloat()))
                    }
                }
        ) {
            layout.draw(this, state.activations, state.litPath, selected)
        }

        Column(Modifier.systemBarsPadding().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(stringResource(R.string.brain_title), style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                stringResource(R.string.brain_legend),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        selected?.let { index ->
            NeuronCard(
                connectome = connectome,
                index = index,
                activity = state.activations.getOrElse(index) { 0f },
                onDismiss = { viewModel.selectNeuron(null) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun NeuronCard(
    connectome: Connectome,
    index: Int,
    activity: Float,
    onDismiss: () -> Unit,
    modifier: Modifier,
) {
    val n = connectome.neurons[index]
    Surface(
        modifier = modifier.fillMaxWidth().padding(10.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(n.cellType, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_close))
                }
            }
            Field(stringResource(R.string.neuron_card_id), n.id)
            Field(stringResource(R.string.neuron_card_side), stringResource(sideLabel(n.side)))
            Field(stringResource(R.string.neuron_card_role), n.role.name)
            if (n.transmitter.isNotEmpty()) Field(stringResource(R.string.neuron_card_nt), n.transmitter)
            Field(stringResource(R.string.neuron_card_in), connectome.incomingCount[index].toString())
            Field(stringResource(R.string.neuron_card_out), connectome.outgoingCount[index].toString())
            Field(stringResource(R.string.neuron_card_activity), "%.2f".format(activity))
        }
    }
}

@Composable
private fun Field(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    }
}

private fun sideLabel(side: String) = when (side) {
    "left" -> R.string.side_left
    "right" -> R.string.side_right
    else -> R.string.side_center
}
