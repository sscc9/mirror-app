package com.example.ui.mirror

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Immutable
data class MirrorUiState(
    val isControlsVisible: Boolean = false, // Default hidden as requested
    val zoomRatio: Float = 1.0f,
    val maxZoomRatio: Float = 5.0f,
    val screenBrightness: Float = 0.8f, // Default to 80% screen brightness
    val isMirrored: Boolean = true, // Default to true for standard mirror view (horizontal-reversed)
    val isGridOn: Boolean = false,
    val isFrozen: Boolean = false,
    val frozenBitmap: Bitmap? = null,
    val isCapturing: Boolean = false,
    val isSavingPhoto: Boolean = false,
    val message: String? = null
)

class MirrorViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MirrorUiState())
    val uiState = _uiState.asStateFlow()

    fun toggleControlsVisibility() {
        _uiState.update { it.copy(isControlsVisible = !it.isControlsVisible) }
    }

    fun setControlsVisible(visible: Boolean) {
        _uiState.update { it.copy(isControlsVisible = visible) }
    }

    fun setZoomRatio(ratio: Float) {
        _uiState.update { state ->
            val clamped = ratio.coerceIn(1.0f, state.maxZoomRatio)
            if (clamped == state.zoomRatio) state else state.copy(zoomRatio = clamped)
        }
    }

    fun adjustZoom(delta: Float) {
        _uiState.update { state ->
            val clamped = (state.zoomRatio + delta).coerceIn(1.0f, state.maxZoomRatio)
            if (clamped == state.zoomRatio) state else state.copy(zoomRatio = clamped)
        }
    }

    fun setMaxZoomRatio(maxRatio: Float) {
        val validMax = maxRatio.coerceAtLeast(1.0f)
        _uiState.update { state ->
            state.copy(
                maxZoomRatio = validMax,
                zoomRatio = state.zoomRatio.coerceIn(1.0f, validMax)
            )
        }
    }

    fun setScreenBrightness(brightness: Float) {
        _uiState.update { state ->
            val clamped = brightness.coerceIn(0.1f, 1.0f)
            if (clamped == state.screenBrightness) state else state.copy(screenBrightness = clamped)
        }
    }

    fun adjustScreenBrightness(delta: Float) {
        _uiState.update { state ->
            val clamped = (state.screenBrightness + delta).coerceIn(0.1f, 1.0f)
            if (clamped == state.screenBrightness) state else state.copy(screenBrightness = clamped)
        }
    }

    fun toggleMirrorMode() {
        _uiState.update { it.copy(isMirrored = !it.isMirrored) }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(isGridOn = !it.isGridOn) }
    }

    fun tryStartCapture(): Boolean {
        var started = false
        _uiState.update { state ->
            if (state.isCapturing || state.isFrozen) {
                state
            } else {
                started = true
                state.copy(isCapturing = true)
            }
        }
        return started
    }

    fun cancelCapture(errorMessage: String? = null) {
        _uiState.update { state ->
            state.copy(
                isCapturing = false,
                message = errorMessage ?: state.message
            )
        }
    }

    fun freezeFrame(bitmap: Bitmap?) {
        _uiState.update {
            it.copy(
                isFrozen = true,
                frozenBitmap = bitmap,
                isCapturing = false,
                isControlsVisible = true
            )
        }
    }

    fun unfreezeFrame() {
        _uiState.update { it.copy(isFrozen = false, frozenBitmap = null, isCapturing = false) }
    }

    fun setSavingPhoto(saving: Boolean) {
        _uiState.update { it.copy(isSavingPhoto = saving) }
    }

    fun showMessage(msg: String?) {
        _uiState.update { it.copy(message = msg) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        _uiState.update { it.copy(frozenBitmap = null) }
        super.onCleared()
    }
}
