package com.feedmyfly.ui.reels

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.feedmyfly.FlyViewModel
import com.feedmyfly.R
import com.feedmyfly.game.FlyState
import com.feedmyfly.ui.fly.FlySprite
import com.feedmyfly.ui.fly.FlyView

/**
 * The joke with a point: swiping reels drives the visual cells that run into the
 * reward dopamine neurons, and in this wiring that route beats the food route.
 * Overdo it and the fly goes blank, which is the overstimulation meter.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReelsScreen(
    viewModel: FlyViewModel,
    state: FlyState,
    sprite: FlySprite?,
    phase: Float,
    onBack: () -> Unit,
) {
    val pager = rememberPagerState(pageCount = { Int.MAX_VALUE })
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.collect { viewModel.swipeReel() }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF14111A))) {
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            ReelCard(page)
        }

        // The fly watching, small in the corner, reacting for real.
        if (sprite != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.35f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).size(130.dp),
            ) {
                FlyView(sprite, state, phase, viewModel.reduceMotion, Modifier.fillMaxSize())
            }
        }

        Column(Modifier.systemBarsPadding().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White)
                }
                Text(stringResource(R.string.reels_title), color = Color.White,
                    style = MaterialTheme.typography.headlineSmall)
            }
            Text(
                stringResource(if (state.overstimulated > 0.5) R.string.reels_jaded else R.string.reels_hint),
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
    }
}

/** Deterministic colourful cards: no random, the page number picks the palette. */
@Composable
private fun ReelCard(page: Int) {
    val palette = PALETTES[Math.floorMod(page, PALETTES.size)]
    val slot = Math.floorMod(page * 7, CAPTIONS.size)
    val caption = stringResource(CAPTIONS[slot]) to stringResource(EMOJI[slot])
    Box(
        Modifier
            .fillMaxSize()
            .padding(10.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(palette)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(caption.second, style = MaterialTheme.typography.displaySmall, color = Color.White)
            Text(
                caption.first,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.92f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(24.dp),
            )
        }
    }
}

private val PALETTES = listOf(
    listOf(Color(0xFFFF6B8B), Color(0xFFFFA26B)),
    listOf(Color(0xFF6BCBFF), Color(0xFF6B7BFF)),
    listOf(Color(0xFF7BE495), Color(0xFF329D9C)),
    listOf(Color(0xFFFFD86B), Color(0xFFFF8E6B)),
    listOf(Color(0xFFB06BFF), Color(0xFFFF6BD6)),
    listOf(Color(0xFF2B5876), Color(0xFF4E4376)),
)

// Captions are nonsense on purpose: the point is the swipe, not the content.
private val CAPTIONS = listOf(
    R.string.reel_caption_1, R.string.reel_caption_2, R.string.reel_caption_3, R.string.reel_caption_4,
    R.string.reel_caption_5, R.string.reel_caption_6, R.string.reel_caption_7, R.string.reel_caption_8,
)

private val EMOJI = listOf(
    R.string.reel_emoji_1, R.string.reel_emoji_2, R.string.reel_emoji_3, R.string.reel_emoji_4,
    R.string.reel_emoji_5, R.string.reel_emoji_6, R.string.reel_emoji_7, R.string.reel_emoji_8,
)
