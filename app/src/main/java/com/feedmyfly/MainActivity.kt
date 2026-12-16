package com.feedmyfly

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.feedmyfly.ui.AppRoot
import com.feedmyfly.ui.theme.FeedMyFlyTheme

class MainActivity : AppCompatActivity() {

    private val viewModel: FlyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FeedMyFlyTheme {
                AppRoot(viewModel)
            }
        }
    }

    override fun onPause() {
        viewModel.onPause()
        super.onPause()
    }
}

/**
 * Per-app language. AppCompat stores the choice itself (see the
 * AppLocalesMetadataHolderService entry in the manifest), so it survives a
 * restart, and changing it recreates the activity while the ViewModel, and with
 * it the fly, stays alive.
 */
object Language {
    const val SYSTEM = ""

    fun current(): String = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        .substringBefore(',').substringBefore('-')

    fun set(tag: String) {
        AppCompatDelegate.setApplicationLocales(
            if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag)
        )
    }
}
