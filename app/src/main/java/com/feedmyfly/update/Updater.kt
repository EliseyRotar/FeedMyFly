package com.feedmyfly.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.feedmyfly.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Where the fly is in the update dance, as the UI needs to see it. */
sealed interface UpdateState {
    data object Idle : UpdateState

    /** A newer build exists. Nothing has been downloaded yet. */
    data class Available(val manifest: UpdateManifest) : UpdateState

    /** [progress] is 0f..1f, or null while the server withholds the size. */
    data class Downloading(val manifest: UpdateManifest, val progress: Float?) : UpdateState

    /** The APK is on disk; the system installer has been asked to open it. */
    data class ReadyToInstall(val manifest: UpdateManifest, val apk: File) : UpdateState

    /** Android 8+ blocks installs until this app is allowed to be an install source. */
    data class NeedsPermission(val manifest: UpdateManifest) : UpdateState

    data class Failed(val manifest: UpdateManifest?, val reason: String) : UpdateState
}

/**
 * Pulls new builds from the project's GitHub releases.
 *
 * Android never lets an app replace itself silently, so the last step is always the
 * system installer asking the user to confirm. That is the whole security model of
 * sideloading and there is no way around it short of shipping on the Play Store.
 */
class Updater(private val context: Context) {

    private val cacheDir: File get() = File(context.cacheDir, "updates")

    /** Null when there is nothing newer, the network is down, or updates are off. */
    suspend fun check(installedVersionCode: Int): UpdateManifest? {
        if (!BuildConfig.SELF_UPDATE || BuildConfig.UPDATE_MANIFEST_URL.isEmpty()) return null
        val body = withContext(Dispatchers.IO) { get(BuildConfig.UPDATE_MANIFEST_URL) } ?: return null
        val manifest = UpdateManifest.parseOrNull(body) ?: return null
        return manifest.takeIf { isNewer(it, installedVersionCode) }
    }

    /** Downloads the APK, reporting 0f..1f (or null when the size is unknown). */
    suspend fun download(
        manifest: UpdateManifest,
        onProgress: (Float?) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            cacheDir.mkdirs()
            // Keep one file per version so a half-finished download is never installed.
            cacheDir.listFiles()?.forEach { it.delete() }
            val target = File(cacheDir, "feedmyfly-${manifest.versionCode}.apk")
            val partial = File(cacheDir, target.name + ".part")

            val connection = open(manifest.apkUrl)
            try {
                check(connection.responseCode == HttpURLConnection.HTTP_OK) {
                    "server said ${connection.responseCode}"
                }
                val total = connection.contentLengthLong.takeIf { it > 0 } ?: manifest.sizeBytes
                var read = 0L
                connection.inputStream.use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            output.write(buffer, 0, n)
                            read += n
                            onProgress(if (total > 0) (read.toFloat() / total).coerceIn(0f, 1f) else null)
                        }
                    }
                }
                check(read > 0) { "empty download" }
            } finally {
                connection.disconnect()
            }
            check(partial.renameTo(target)) { "could not finish the download" }
            target
        }
    }

    /** True when Android will let this app hand an APK to the installer. */
    fun canInstall(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    /** Opens the settings page where the user grants "install unknown apps". */
    fun permissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Hands the downloaded APK to the system installer. The user still confirms. */
    fun installIntent(apk: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Throws away anything downloaded, e.g. after a successful install. */
    fun clearCache() {
        cacheDir.listFiles()?.forEach { it.delete() }
    }

    private fun get(url: String): String? = runCatching {
        val connection = open(url)
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.bufferedReader().readText()
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun open(url: String): HttpURLConnection {
        require(url.startsWith("https://")) { "updates must come over https" }
        return (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true // GitHub redirects release downloads to its CDN.
            setRequestProperty("Accept", "*/*")
            // Deliberately no identifying header: the app must not phone home with who runs it.
            setRequestProperty("User-Agent", "FeedMyFly-Updater")
        }
    }
}
