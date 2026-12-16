package com.feedmyfly.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.feedmyfly.game.FlyState
import com.feedmyfly.game.Posture
import com.feedmyfly.game.Room
import com.feedmyfly.ui.fly.FlySprite
import com.feedmyfly.ui.fly.FlyView
import com.feedmyfly.ui.rooms.RoomScene
import com.feedmyfly.ui.theme.FeedMyFlyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the fly and the rooms on the JVM and writes PNGs to build/screenshots,
 * so the look can be checked without a device. Not an assertion test: it fails
 * only if a screen cannot be drawn at all.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule val compose = createComposeRule()

    private fun shoot(name: String) {
        val dir = File("build/screenshots").apply { mkdirs() }
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun flyPostures() {
        for (posture in listOf(Posture.IDLE, Posture.EATING, Posture.GROOMING, Posture.STARING, Posture.SLEEPING)) {
            compose.setContent {
                val sprite = FlySprite.load(LocalContext.current)
                FeedMyFlyTheme {
                    Box(Modifier.fillMaxSize()) {
                        RoomScene(Room.KITCHEN, 0.3f, false, Modifier.fillMaxSize())
                        FlyView(
                            sprite,
                            FlyState(
                                posture = posture,
                                proboscis = if (posture == Posture.EATING) 1.0 else 0.0,
                                groomAmount = if (posture == Posture.GROOMING) 1.0 else 0.0,
                                wingBeat = 0.25,
                            ),
                            phase = 0.3f, reduceMotion = false,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            shoot("fly_${posture.name.lowercase()}")
        }
    }

    @Test fun rooms() {
        for (room in Room.entries) {
            compose.setContent {
                FeedMyFlyTheme { RoomScene(room, 0.3f, room == Room.BEDROOM, Modifier.fillMaxSize()) }
            }
            shoot("room_${room.name.lowercase()}")
        }
    }
}
