package com.feedmyfly.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.feedmyfly.FlyViewModel
import com.feedmyfly.R
import com.feedmyfly.game.FlyState
import com.feedmyfly.game.Food
import com.feedmyfly.game.Posture
import com.feedmyfly.game.Room
import com.feedmyfly.ui.Screen
import com.feedmyfly.ui.fly.FlySprite
import com.feedmyfly.ui.fly.FlyView
import com.feedmyfly.ui.rooms.RoomScene
import com.feedmyfly.ui.rooms.vignette

@Composable
fun HomeScreen(
    viewModel: FlyViewModel,
    state: FlyState,
    sprite: FlySprite?,
    phase: Float,
    onNavigate: (Screen) -> Unit,
    onSettings: () -> Unit,
) {
    val night = state.room == Room.BEDROOM || state.asleep
    Box(Modifier.fillMaxSize()) {
        RoomScene(state.room, phase, night, Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) { vignette() }

        // The fly itself, and the gestures that reach its sensory neurons.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(state.room) {
                    when (state.room) {
                        Room.BATH -> detectDragGestures(
                            onDrag = { _, _ -> viewModel.rub() },
                        )
                        else -> detectTapGestures { offset ->
                            viewModel.loom(if (offset.x < size.width / 2f) "left" else "right")
                        }
                    }
                }
        ) {
            if (sprite != null) {
                // The fly stands on the room's surface, not in the middle of the
                // screen: its feet sit just above the bottom panel.
                FlyView(
                    sprite = sprite, state = state, phase = phase,
                    reduceMotion = viewModel.reduceMotion,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.76f)
                        .aspectRatio(1f)
                        .padding(bottom = 150.dp),
                )
            }
        }

        TopBar(state, onNavigate, onSettings, Modifier.align(Alignment.TopCenter))
        BottomPanel(viewModel, state, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun TopBar(state: FlyState, onNavigate: (Screen) -> Unit, onSettings: () -> Unit, modifier: Modifier) {
    Column(modifier.systemBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.weight(1f),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = stringResource(statusLabel(state.posture)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Needle(stringResource(R.string.need_hunger), state.hunger.toFloat(), Color(0xFFD9733C), invert = true)
                    Needle(stringResource(R.string.need_energy), state.energy.toFloat(), Color(0xFF6FAE5A))
                    Needle(stringResource(R.string.need_clean), (1 - state.dirt).toFloat(), Color(0xFF5FA8C4))
                    Needle(stringResource(R.string.need_dopamine), state.dopamine.toFloat(), Color(0xFFCB5EA8))
                }
            }
            Spacer(Modifier.width(8.dp))
            Column {
                RoundIcon(Icons.Default.Hub) { onNavigate(Screen.BRAIN) }
                RoundIcon(Icons.Default.PlayArrow) { onNavigate(Screen.REELS) }
                RoundIcon(Icons.Default.Science) { onNavigate(Screen.DEX) }
                RoundIcon(Icons.Default.Info) { onNavigate(Screen.ABOUT) }
                RoundIcon(Icons.Default.Settings) { onSettings() }
            }
        }
    }
}

@Composable
private fun RoundIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        modifier = Modifier.padding(bottom = 6.dp),
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(42.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Needle(label: String, value: Float, color: Color, invert: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(74.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            color = color,
            trackColor = color.copy(alpha = 0.18f),
            modifier = Modifier.weight(1f).height(9.dp).clip(RoundedCornerShape(5.dp)),
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun BottomPanel(viewModel: FlyViewModel, state: FlyState, modifier: Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
    ) {
        Column(Modifier.systemBarsPadding().padding(14.dp)) {
            Text(
                text = stringResource(roomHint(state)),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            )
            if (state.room == Room.KITCHEN) FoodRow(viewModel, state)
            if (state.room == Room.GARDEN) OdorRow(viewModel)
            Spacer(Modifier.height(10.dp))
            RoomSwitcher(viewModel, state)
        }
    }
}

@Composable
private fun FoodRow(viewModel: FlyViewModel, state: FlyState) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Food.entries) { food ->
            val enabled = food.sugar <= 0.5 || state.hunger > 0.1
            FilledTonalButton(
                onClick = { viewModel.feed(food) },
                enabled = enabled,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp
                ),
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(foodArt(food)),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(foodLabel(food)))
            }
        }
    }
}

@Composable
private fun OdorRow(viewModel: FlyViewModel) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(viewModel.connectome.glomeruli) { g ->
            FilledTonalButton(onClick = { viewModel.smell(g) }) { Text(g) }
        }
    }
}

@Composable
private fun RoomSwitcher(viewModel: FlyViewModel, state: FlyState) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Room.entries.forEach { room ->
            val selected = state.room == room
            Card(
                onClick = { viewModel.enter(room) },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    stringResource(roomLabel(room)),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 2.dp),
                )
            }
        }
    }
}

private fun statusLabel(p: Posture) = when (p) {
    Posture.IDLE -> R.string.status_idle
    Posture.EATING -> R.string.status_eating
    Posture.GROOMING -> R.string.status_grooming
    Posture.BUZZING -> R.string.status_buzzing
    Posture.FLYING -> R.string.status_flying
    Posture.SLEEPING -> R.string.status_sleeping
    Posture.STARING -> R.string.status_staring
}

private fun roomLabel(r: Room) = when (r) {
    Room.KITCHEN -> R.string.room_kitchen
    Room.BATH -> R.string.room_bath
    Room.BEDROOM -> R.string.room_bedroom
    Room.GARDEN -> R.string.room_garden
}

private fun foodArt(f: Food) = when (f) {
    Food.SUGAR -> R.drawable.prop_food_sugar
    Food.BANANA -> R.drawable.prop_food_banana
    Food.APPLE -> R.drawable.prop_food_apple
    Food.COFFEE -> R.drawable.prop_food_bitter
    Food.VINEGAR -> R.drawable.prop_drop_water
}

private fun foodLabel(f: Food) = when (f) {
    Food.SUGAR -> R.string.food_sugar
    Food.BANANA -> R.string.food_banana
    Food.APPLE -> R.string.food_apple
    Food.COFFEE -> R.string.food_coffee
    Food.VINEGAR -> R.string.food_vinegar
}

private fun roomHint(state: FlyState) = when (state.room) {
    Room.KITCHEN -> if (state.hunger > 0.1) R.string.kitchen_hint else R.string.kitchen_full
    Room.BATH -> R.string.bath_hint
    Room.BEDROOM -> if (state.asleep) R.string.bed_asleep else R.string.bed_hint
    Room.GARDEN -> R.string.garden_hint
}
