package com.feedmyfly.ui

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The fly is assembled at runtime from fly_manifest.json by resource name, so a
 * part file that goes missing, or a shrink rule that drops one, would leave the
 * fly invisible with no compile error. These checks run on every build.
 */
class FlyManifestTest {

    private val manifest = Json.parseToJsonElement(
        File("src/main/assets/fly_manifest.json").readText()
    ).jsonObject
    private val drawables = File("src/main/res/drawable-nodpi")

    @Test fun everyPartInTheManifestHasItsImage() {
        val parts = manifest.getValue("parts").jsonArray
        assertTrue("manifest should describe the whole fly", parts.size >= 20)
        parts.forEach {
            val file = it.jsonObject.getValue("file").jsonPrimitive.content
            assertTrue("missing drawable $file.png", File(drawables, "$file.png").isFile)
        }
    }

    @Test fun thePartsNeededForEveryAnimationArePresent() {
        val names = manifest.getValue("parts").jsonArray
            .map { it.jsonObject.getValue("name").jsonPrimitive.content }.toSet()
        val required = listOf(
            "shadow", "thorax", "head", "abdomen", "proboscis",
            "wing_l", "wing_r", "antenna_l", "antenna_r",
            "leg_l1_upper", "leg_l1_lower", "leg_r1_upper", "leg_r1_lower",
        )
        required.forEach { assertTrue("the fly needs a $it part", it in names) }
    }

    @Test fun eyesAreDescribedSoEyelidsCanBeDrawn() {
        val eyes = manifest.getValue("eyes").jsonObject
        listOf("eye_l", "eye_r").forEach { key ->
            val e = eyes.getValue(key).jsonObject
            listOf("cx", "cy", "rx", "ry").forEach { f ->
                assertTrue("$key needs $f", e.containsKey(f))
            }
        }
    }

    @Test fun shrinkRulesKeepTheByNameResources() {
        val keep = File("src/main/res/raw/keep.xml")
        assertTrue("keep.xml must exist or release builds strip the fly", keep.isFile)
        val text = keep.readText()
        listOf("@drawable/fly_", "@drawable/room_", "@drawable/prop_", "@raw/sfx_").forEach {
            assertTrue("keep.xml must list $it", text.contains(it))
        }
    }

    @Test fun everyRoomHasArt() {
        listOf("kitchen", "bath", "bedroom", "garden").forEach {
            assertTrue("missing room_$it.webp", File(drawables, "room_$it.webp").isFile)
        }
    }
}
