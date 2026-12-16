package com.feedmyfly.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManifestTest {

    private val good = """
        {
          "versionCode": 4,
          "versionName": "2.2.0",
          "apkUrl": "https://github.com/EliseyRotar/FeedMyFly/releases/download/v2.2.0/app-sideload-release.apk",
          "sizeBytes": 8123456,
          "notes": "Quieter wings."
        }
    """.trimIndent()

    @Test
    fun readsAReleaseManifest() {
        val m = requireNotNull(UpdateManifest.parseOrNull(good))
        assertEquals(4, m.versionCode)
        assertEquals("2.2.0", m.versionName)
        assertEquals(8123456L, m.sizeBytes)
        assertEquals("Quieter wings.", m.notes)
    }

    @Test
    fun onlyOffersNewerBuilds() {
        val m = UpdateManifest.parseOrNull(good)!!
        assertTrue(isNewer(m, installedVersionCode = 3))
        assertFalse(isNewer(m, installedVersionCode = 4))
        assertFalse(isNewer(m, installedVersionCode = 9))
    }

    @Test
    fun refusesAnApkFromAnywhereElse() {
        // The whole point: a manifest can never redirect the app at someone else's download.
        val elsewhere = good.replace(
            "https://github.com/EliseyRotar/FeedMyFly/releases/",
            "https://example.invalid/releases/",
        )
        assertNull(UpdateManifest.parseOrNull(elsewhere))
    }

    @Test
    fun refusesPlainHttp() {
        val insecure = good.replace("https://github.com", "http://github.com")
        assertNull(UpdateManifest.parseOrNull(insecure))
    }

    @Test
    fun survivesRubbish() {
        // A truncated or half-written file must never crash the app on launch.
        assertNull(UpdateManifest.parseOrNull(""))
        assertNull(UpdateManifest.parseOrNull("not json at all"))
        assertNull(UpdateManifest.parseOrNull("""{"versionCode": 4}"""))
        assertNull(UpdateManifest.parseOrNull(good.replace("\"versionCode\": 4", "\"versionCode\": 0")))
    }

    @Test
    fun ignoresFieldsAddedLater() {
        // An older app must keep working when a future release adds keys to the file.
        val future = good.dropLast(1) + """, "minSdk": 26, "sha256": "abc"}"""
        assertNotNull(UpdateManifest.parseOrNull(future))
    }
}
