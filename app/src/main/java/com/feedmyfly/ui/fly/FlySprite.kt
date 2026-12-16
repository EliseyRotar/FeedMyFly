package com.feedmyfly.ui.fly

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.float
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** One layer of the fly, positioned in the 1024-unit "fly space" of the manifest. */
class FlyPart(
    val name: String,
    val image: ImageBitmap,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    pivotX: Float,
    pivotY: Float,
    val z: Int,
) {
    val pivot = Offset(pivotX, pivotY)
    /** Pivot in the part's own coordinates. */
    val localPivot = Offset(pivotX - x, pivotY - y)
}

class EyeShape(val cx: Float, val cy: Float, val rx: Float, val ry: Float, val rotationDeg: Float)

/**
 * The layered fly artwork. Parts are drawn in z order and rotated around their
 * joints, so the same drawing can walk, groom, eat and fly.
 */
class FlySprite(
    val space: Float,
    val parts: List<FlyPart>,
    val eyeLeft: EyeShape?,
    val eyeRight: EyeShape?,
) {
    private val byName = parts.associateBy { it.name }
    operator fun get(name: String): FlyPart? = byName[name]
    val ordered: List<FlyPart> = parts.sortedBy { it.z }

    companion object {
        fun load(context: Context): FlySprite {
            val text = context.assets.open("fly_manifest.json").bufferedReader().use { it.readText() }
            val root = Json.parseToJsonElement(text).jsonObject
            val space = root.getValue("space").jsonPrimitive.float
            val scale = root["scale"]?.jsonPrimitive?.float ?: 1f
            val res = context.resources
            val parts = root.getValue("parts").jsonArray.mapNotNull { el ->
                val o = el.jsonObject
                val file = o.getValue("file").jsonPrimitive.content
                val id = res.getIdentifier(file, "drawable", context.packageName)
                if (id == 0) return@mapNotNull null
                val opts = BitmapFactory.Options().apply { inScaled = false }
                val bmp = res.openRawResource(id).use { BitmapFactory.decodeStream(it, null, opts) }
                    ?: return@mapNotNull null
                FlyPart(
                    name = o.getValue("name").jsonPrimitive.content,
                    image = bmp.asImageBitmap(),
                    x = o.getValue("x").jsonPrimitive.float,
                    y = o.getValue("y").jsonPrimitive.float,
                    w = o["w"]?.jsonPrimitive?.float ?: (bmp.width / scale),
                    h = o["h"]?.jsonPrimitive?.float ?: (bmp.height / scale),
                    pivotX = o["pivotX"]?.jsonPrimitive?.float ?: o.getValue("x").jsonPrimitive.float,
                    pivotY = o["pivotY"]?.jsonPrimitive?.float ?: o.getValue("y").jsonPrimitive.float,
                    z = o["z"]?.jsonPrimitive?.int() ?: 0,
                )
            }
            val eyes = root["eyes"]?.jsonObject
            fun eye(key: String): EyeShape? = eyes?.get(key)?.jsonObject?.let {
                EyeShape(
                    it.getValue("cx").jsonPrimitive.float, it.getValue("cy").jsonPrimitive.float,
                    it.getValue("rx").jsonPrimitive.float, it.getValue("ry").jsonPrimitive.float,
                    it["rotationDeg"]?.jsonPrimitive?.float ?: 0f,
                )
            }
            return FlySprite(space, parts, eye("eye_l"), eye("eye_r"))
        }

        private fun kotlinx.serialization.json.JsonPrimitive.int(): Int = content.toFloat().toInt()
    }
}
