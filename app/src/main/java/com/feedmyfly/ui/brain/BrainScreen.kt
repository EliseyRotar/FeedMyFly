package com.feedmyfly.ui.brain

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feedmyfly.FlyViewModel
import com.feedmyfly.R
import com.feedmyfly.brain.Connectome
import com.feedmyfly.game.FlyState

private val BG = Color(0xFF120F1A)
private val BG2 = Color(0xFF1B1726)

/**
 * Live map of the brain. The layout is a pure function of the data: five bands
 * (feeding, escape, reward, grooming, learning), sensors on the left,
 * interneurons in the middle, motor and dopamine neurons on the right. A neuron
 * in more than one circuit is drawn once, in its first band. Nothing moves
 * unless the real neuron it stands for is firing.
 */
@Composable
fun BrainScreen(viewModel: FlyViewModel, state: FlyState, onBack: () -> Unit) {
    val connectome = viewModel.connectome
    val layout = remember(connectome) { BrainLayout(connectome) }
    val selected by viewModel.selectedNeuron.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val topInset = with(density) { 150.dp.toPx() }
    val bottomInset = with(density) { 40.dp.toPx() }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BG, BG2)))
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(layout) {
                    detectTapGestures { p ->
                        viewModel.selectNeuron(
                            layout.hitTest(p, size.width.toFloat(), size.height.toFloat(), topInset, bottomInset)
                        )
                    }
                }
        ) {
            layout.draw(this, state.activations, state.litPath, selected, topInset, bottomInset)
        }

        BandLabels(topInset, bottomInset, density)

        Column(Modifier.systemBarsPadding().padding(horizontal = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = Color.White,
                    )
                }
                Text(
                    stringResource(R.string.brain_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
            }
            Text(
                stringResource(R.string.brain_legend),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
            )
            Row(Modifier.padding(start = 12.dp)) {
                Dot(Color(0xFFE8A33D)); Label("sense")
                Spacer(Modifier.width(10.dp))
                Dot(Color(0xFFBFAE92)); Label("relay")
                Spacer(Modifier.width(10.dp))
                Dot(Color(0xFFE2703A)); Label("motor")
                Spacer(Modifier.width(10.dp))
                Dot(Color(0xFFD94FA0)); Label("dopamine")
            }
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
private fun Dot(color: Color) {
    Box(Modifier.size(9.dp).clip(CircleShape).background(color))
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White.copy(alpha = 0.55f),
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun BandLabels(topInset: Float, bottomInset: Float, density: androidx.compose.ui.unit.Density) {
    val labels = listOf(
        R.string.brain_band_feed, R.string.brain_band_escape, R.string.brain_band_reward,
        R.string.brain_band_groom, R.string.brain_band_learn,
    )
    Column(Modifier.fillMaxSize()) {
        Spacer(Modifier.height(with(density) { topInset.toDp() }))
        labels.forEach { res ->
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Text(
                    stringResource(res).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.padding(start = 10.dp, top = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(with(density) { bottomInset.toDp() }))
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
        color = Color(0xFF241F31),
        tonalElevation = 6.dp,
    ) {
        Column(Modifier.padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    n.cellType,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close),
                        tint = Color.White)
                }
            }
            Field(stringResource(R.string.neuron_card_id), n.id, mono = true)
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
private fun Field(label: String, value: String, mono: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            style = if (mono) MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
            else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
    }
}

private fun sideLabel(side: String) = when (side) {
    "left" -> R.string.side_left
    "right" -> R.string.side_right
    else -> R.string.side_center
}
