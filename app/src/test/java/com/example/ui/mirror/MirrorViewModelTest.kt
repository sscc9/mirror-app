package com.example.ui.mirror

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MirrorViewModelTest {

    @Test
    fun initialState_matchesExpectedDefaults() {
        val vm = MirrorViewModel()
        val state = vm.uiState.value

        assertFalse(state.isControlsVisible)
        assertEquals(1.0f, state.zoomRatio, 0.0001f)
        assertEquals(0.8f, state.screenBrightness, 0.0001f)
        assertTrue(state.isMirrored)
        assertFalse(state.isGridOn)
        assertFalse(state.isFrozen)
        assertNull(state.frozenBitmap)
        assertFalse(state.isCapturing)
        assertFalse(state.isSavingPhoto)
        assertNull(state.message)
    }

    @Test
    fun zoomAndMaxZoom_clampsCorrectly() {
        val vm = MirrorViewModel()
        vm.setMaxZoomRatio(4.0f)
        vm.setZoomRatio(10.0f)
        assertEquals(4.0f, vm.uiState.value.zoomRatio, 0.0001f)

        vm.adjustZoom(-5.0f)
        assertEquals(1.0f, vm.uiState.value.zoomRatio, 0.0001f)

        vm.setZoomRatio(3.5f)
        vm.setMaxZoomRatio(2.0f)
        assertEquals(2.0f, vm.uiState.value.zoomRatio, 0.0001f)

        vm.setMaxZoomRatio(0.5f)
        assertEquals(1.0f, vm.uiState.value.maxZoomRatio, 0.0001f)
        assertEquals(1.0f, vm.uiState.value.zoomRatio, 0.0001f)
    }

    @Test
    fun brightness_clampsWithinRange() {
        val vm = MirrorViewModel()
        vm.setScreenBrightness(2.0f)
        assertEquals(1.0f, vm.uiState.value.screenBrightness, 0.0001f)

        vm.adjustScreenBrightness(-2.0f)
        assertEquals(0.1f, vm.uiState.value.screenBrightness, 0.0001f)
    }

    @Test
    fun captureGuardAndFreezeFlow_preventsDoubleCapture() {
        val vm = MirrorViewModel()

        assertTrue(vm.tryStartCapture())
        assertTrue(vm.uiState.value.isCapturing)
        assertFalse(vm.tryStartCapture())

        vm.freezeFrame(null)
        assertTrue(vm.uiState.value.isFrozen)
        assertFalse(vm.uiState.value.isCapturing)
        assertTrue(vm.uiState.value.isControlsVisible)
        assertFalse(vm.tryStartCapture())

        vm.unfreezeFrame()
        assertFalse(vm.uiState.value.isFrozen)
        assertTrue(vm.tryStartCapture())

        vm.cancelCapture("定格失败")
        assertFalse(vm.uiState.value.isCapturing)
        assertEquals("定格失败", vm.uiState.value.message)

        vm.clearMessage()
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun toggles_updateFlags() {
        val vm = MirrorViewModel()

        vm.toggleControlsVisibility()
        assertTrue(vm.uiState.value.isControlsVisible)

        vm.toggleMirrorMode()
        assertFalse(vm.uiState.value.isMirrored)

        vm.toggleGrid()
        assertTrue(vm.uiState.value.isGridOn)
    }
}
