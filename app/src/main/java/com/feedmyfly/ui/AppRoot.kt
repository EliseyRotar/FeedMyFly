package com.feedmyfly.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feedmyfly.FlyViewModel
import com.feedmyfly.ui.about.AboutScreen
import com.feedmyfly.ui.brain.BrainScreen
import com.feedmyfly.ui.dex.NeurodexScreen
import com.feedmyfly.ui.fly.FlySprite
import com.feedmyfly.ui.home.HomeScreen
import com.feedmyfly.ui.reels.ReelsScreen
import com.feedmyfly.ui.settings.SettingsSheet
import com.feedmyfly.ui.update.UpdateBanner
import com.feedmyfly.update.UpdateState
import com.feedmyfly.update.UpdateViewModel

enum class Screen { HOME, BRAIN, REELS, DEX, ABOUT }

@Composable
fun AppRoot(viewModel: FlyViewModel, updateViewModel: UpdateViewModel = viewModel()) {
    val context = LocalContext.current
    val sprite = remember { runCatching { FlySprite.load(context) }.getOrNull() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val fact by viewModel.fact.collectAsStateWithLifecycle()
    var screen by remember { mutableStateOf(Screen.HOME) }
    var settingsOpen by remember { mutableStateOf(false) }
    val update by updateViewModel.state.collectAsStateWithLifecycle()

    // One look for a new build per launch. It is silent unless there is something newer.
    LaunchedEffect(Unit) { updateViewModel.checkOnLaunch() }

    // One shared animation clock so every part of the fly moves together.
    val transition = rememberInfiniteTransition(label = "clock")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (screen) {
            Screen.HOME -> HomeScreen(viewModel, state, sprite, phase, onNavigate = { screen = it },
                onSettings = { settingsOpen = true })
            Screen.BRAIN -> BrainScreen(viewModel, state, onBack = { screen = Screen.HOME })
            Screen.REELS -> ReelsScreen(viewModel, state, sprite, phase, onBack = { screen = Screen.HOME })
            Screen.DEX -> NeurodexScreen(viewModel, state, onBack = { screen = Screen.HOME })
            Screen.ABOUT -> AboutScreen(viewModel, state, onBack = { screen = Screen.HOME })
        }

        AnimatedVisibility(
            visible = fact != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            fact?.let { FactPopup(it, onDismiss = viewModel::dismissFact) }
        }

        // Above the game, below the fact popup: it informs, it never interrupts.
        UpdateBanner(
            state = update,
            onUpdate = {
                when (val u = update) {
                    is UpdateState.ReadyToInstall -> context.startActivity(updateViewModel.installIntent(u))
                    else -> updateViewModel.primaryAction()
                }
            },
            onDismiss = updateViewModel::dismiss,
            onGrantPermission = {
                context.startActivity(updateViewModel.permissionIntent())
                updateViewModel.retryAfterPermission()
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        )

        if (settingsOpen) SettingsSheet(viewModel, onDismiss = { settingsOpen = false })
    }
}
