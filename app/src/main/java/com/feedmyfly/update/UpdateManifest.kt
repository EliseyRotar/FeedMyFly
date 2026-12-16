package com.feedmyfly.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What CI publishes next to each release APK, as `update.json`.
 *
 * It is deliberately a plain file on the release, not a GitHub API call: the API
 * rate-limits anonymous clients to 60 requests an hour per IP, and a whole school
 * or household shares one IP.
 */
@Serializable
data class UpdateManifest(
    @SerialName("versionCode") val versionCode: Int,
    @SerialName("versionName") val versionName: String,
    @SerialName("apkUrl") val apkUrl: String,
    @SerialName("sizeBytes") val sizeBytes: Long = 0L,
    @SerialName("notes") val notes: String = "",
) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** Returns null rather than throwing: a broken manifest must never crash the app. */
        fun parseOrNull(text: String): UpdateManifest? = runCatching {
            val m = json.decodeFromString<UpdateManifest>(text)
            // An APK can only come from the project's own releases. Anything else is
            // either a mistake or someone redirecting the app at a hostile download.
            require(m.apkUrl.startsWith("https://github.com/EliseyRotar/FeedMyFly/releases/"))
            require(m.versionCode > 0)
            m
        }.getOrNull()
    }
}

/** True when [manifest] describes a build newer than the one running. */
fun isNewer(manifest: UpdateManifest, installedVersionCode: Int): Boolean =
    manifest.versionCode > installedVersionCode
