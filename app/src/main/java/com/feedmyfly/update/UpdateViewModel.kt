package com.feedmyfly.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.feedmyfly.BuildConfig
import com.feedmyfly.game.SaveStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Drives the update banner. Kept apart from [com.feedmyfly.FlyViewModel] so that nothing
 * about shipping builds leaks into the simulation.
 */
class UpdateViewModel(app: Application) : AndroidViewModel(app) {

    private val updater = Updater(app)
    private val store = SaveStore(app)

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    var autoUpdate: Boolean = store.autoUpdate
        set(v) {
            field = v
            store.autoUpdate = v
            if (!v) _state.value = UpdateState.Idle
        }

    /** Called once per launch. Silent when there is nothing new or the network is away. */
    fun checkOnLaunch() {
        if (!BuildConfig.SELF_UPDATE || !autoUpdate) return
        if (_state.value !is UpdateState.Idle) return
        viewModelScope.launch {
            val manifest = updater.check(BuildConfig.VERSION_CODE) ?: return@launch
            if (manifest.versionCode == store.skippedVersionCode) return@launch
            _state.value = UpdateState.Available(manifest)
        }
    }

    /**
     * The banner's one confirming button. What it means depends on where we are:
     * download, install, or try the download again.
     */
    fun primaryAction() {
        when (val s = _state.value) {
            is UpdateState.Available -> startDownload(s.manifest)
            is UpdateState.Failed -> s.manifest?.let { startDownload(it) }
            is UpdateState.ReadyToInstall -> Unit // The caller fires installIntent.
            else -> Unit
        }
    }

    private fun startDownload(manifest: UpdateManifest) {
        if (!updater.canInstall()) {
            _state.value = UpdateState.NeedsPermission(manifest)
            return
        }
        _state.value = UpdateState.Downloading(manifest, 0f)
        viewModelScope.launch {
            val result = updater.download(manifest) { progress ->
                _state.value = UpdateState.Downloading(manifest, progress)
            }
            _state.value = result.fold(
                onSuccess = { UpdateState.ReadyToInstall(manifest, it) },
                onFailure = { UpdateState.Failed(manifest, it.message ?: "download failed") },
            )
        }
    }

    /** The user came back from the settings page where they allowed unknown sources. */
    fun retryAfterPermission() {
        val manifest = (_state.value as? UpdateState.NeedsPermission)?.manifest ?: return
        _state.value = UpdateState.Available(manifest)
        if (updater.canInstall()) startDownload(manifest)
    }

    /** "Not now": stop mentioning this particular version. */
    fun dismiss() {
        val manifest = when (val s = _state.value) {
            is UpdateState.Available -> s.manifest
            is UpdateState.NeedsPermission -> s.manifest
            is UpdateState.ReadyToInstall -> s.manifest
            is UpdateState.Failed -> s.manifest
            else -> null
        }
        if (manifest != null) store.skippedVersionCode = manifest.versionCode
        updater.clearCache()
        _state.value = UpdateState.Idle
    }

    fun permissionIntent() = updater.permissionIntent()

    fun installIntent(state: UpdateState.ReadyToInstall) = updater.installIntent(state.apk)
}
