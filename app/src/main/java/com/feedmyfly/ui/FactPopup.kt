package com.feedmyfly.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.feedmyfly.R
import com.feedmyfly.game.FactRole

/** A small card the first time each kind of neuron fires. One fact, nothing invented. */
@Composable
fun FactPopup(fact: FactRole, onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)), Alignment.BottomCenter) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
        ) {
            Column(Modifier.padding(20.dp)) {
                Text(stringResource(R.string.fact_title), style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(factText(fact)), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(14.dp))
                Button(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.fact_got_it))
                }
            }
        }
    }
}

fun factText(fact: FactRole): Int = when (fact) {
    FactRole.MOTOR_FEED -> R.string.fact_motor_feed
    FactRole.MOTOR_ESCAPE -> R.string.fact_motor_escape
    FactRole.SENSORY_LOOM -> R.string.fact_sensory_loom
    FactRole.REWARD_PAM -> R.string.fact_reward_pam
    FactRole.SENSORY_REEL -> R.string.fact_sensory_reel
    FactRole.SENSORY_JON -> R.string.fact_sensory_jon
    FactRole.SENSORY_SUGAR -> R.string.fact_sensory_sugar
    FactRole.SENSORY_BITTER -> R.string.fact_sensory_bitter
    FactRole.MOTOR_GROOM -> R.string.fact_motor_groom
    FactRole.KC -> R.string.fact_kc
    FactRole.MBON -> R.string.fact_mbon
    FactRole.PUNISH_PPL1 -> R.string.fact_punish_ppl1
}
