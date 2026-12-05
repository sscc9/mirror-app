package com.example.ui.mirror

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Matrix
import android.view.WindowManager
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ZoomState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun MirrorScreen(
    viewModel: MirrorViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cameraPermissionState = rememberPermissionState(android.Manifest.permission.CAMERA)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Black
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (cameraPermissionState.status.isGranted) {
                MirrorContent(viewModel = viewModel, uiState = uiState)
            } else {
                PermissionRequestScreen(
                    onRequestPermission = { cameraPermissionState.launchPermissionRequest() }
                )
            }

            MirrorMessageBanner(
                message = uiState.message,
                onDismiss = viewModel::clearMessage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 120.dp, start = 24.dp, end = 24.dp)
            )
        }
    }
}

@Composable
private fun MirrorMessageBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    message?.let { msg ->
        Box(
            modifier = modifier
                .shadow(12.dp, RoundedCornerShape(20.dp))
                .background(Color(0xE61C1C1E), RoundedCornerShape(20.dp))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .testTag("app_snackbar")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = msg,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "确定",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onDismiss)
                )
            }
        }

        LaunchedEffect(msg) {
            delay(3000)
            onDismiss()
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun MirrorContent(
    viewModel: MirrorViewModel,
    uiState: MirrorUiState
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    // 1. CRITICAL TECHNICAL POINT: CameraX PreviewView COMPATIBLE Mode
    // Uses TextureView so frames enter the standard composition pipeline for LiquidGlass AGSL sampling
    var camera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val captureExecutor = remember { Dispatchers.Default.asExecutor() }

    // Screen Brightness controller (restore default brightness on dispose)
    LaunchedEffect(uiState.screenBrightness) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val lp = activity.window.attributes
        val target = uiState.screenBrightness.coerceIn(0.1f, 1.0f)
        if (lp.screenBrightness != target) {
            lp.screenBrightness = target
            activity.window.attributes = lp
        }
    }
    DisposableEffect(context) {
        onDispose {
            val activity = context as? Activity ?: return@onDispose
            val lp = activity.window.attributes
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            activity.window.attributes = lp
        }
    }

    // Apply Zoom to hardware camera controller
    LaunchedEffect(uiState.zoomRatio, camera) {
        camera?.cameraControl?.setZoomRatio(uiState.zoomRatio)
    }

    // Observe real hardware zoom capabilities accurately
    DisposableEffect(camera, lifecycleOwner) {
        val zoomLiveData = camera?.cameraInfo?.zoomState
        val observer = Observer<ZoomState> { state ->
            viewModel.setMaxZoomRatio(state.maxZoomRatio.coerceAtMost(5.0f))
        }
        zoomLiveData?.observe(lifecycleOwner, observer)
        onDispose {
            zoomLiveData?.removeObserver(observer)
        }
    }

    // Initialize CameraX without blocking main or IO thread
    LaunchedEffect(lifecycleOwner) {
        try {
            val cameraProvider = awaitCameraProvider(context)
            cameraProviderRef = cameraProvider

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

            cameraProvider.unbindAll()
            val viewPort = previewView.viewPort
            camera = if (viewPort != null) {
                val useCaseGroup = UseCaseGroup.Builder()
                    .addUseCase(preview)
                    .addUseCase(imageCapture)
                    .setViewPort(viewPort)
                    .build()
                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, useCaseGroup)
            } else {
                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageCapture)
            }
        } catch (exc: Exception) {
            viewModel.showMessage("相机初始化失败: ${exc.localizedMessage}")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraProviderRef?.unbindAll()
            camera = null
        }
    }

    // Gesture and Panel States
    var lastPanelInteractionTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val backdrop = rememberLayerBackdrop()

    var isBrightnessSliding by remember { mutableStateOf(false) }
    var showBrightnessHUD by remember { mutableStateOf(false) }

    var isZoomSliding by remember { mutableStateOf(false) }
    var showZoomHUD by remember { mutableStateOf(false) }

    var activeDragRegion by remember { mutableStateOf<String?>(null) } // "left" or "right"

    // 5秒无操作自动隐藏底部功能面板
    LaunchedEffect(uiState.isControlsVisible, lastPanelInteractionTime) {
        if (uiState.isControlsVisible) {
            delay(5000)
            viewModel.setControlsVisible(false)
        }
    }

    // 800ms 自动淡出左侧亮度 HUD（仅在开始/结束拖动时切换状态，避免拖动中高频重启协程）
    LaunchedEffect(isBrightnessSliding) {
        if (isBrightnessSliding) {
            showBrightnessHUD = true
        } else if (showBrightnessHUD) {
            delay(800)
            showBrightnessHUD = false
        }
    }

    // 800ms 自动淡出右侧缩放 HUD
    LaunchedEffect(isZoomSliding) {
        if (isZoomSliding) {
            showZoomHUD = true
        } else if (showZoomHUD) {
            delay(800)
            showZoomHUD = false
        }
    }

    val latestUiState by rememberUpdatedState(uiState)

    val onShutterClick = remember(imageCapture, captureExecutor, viewModel) {
        {
            lastPanelInteractionTime = System.currentTimeMillis()
            val state = latestUiState
            if (state.isFrozen) {
                viewModel.unfreezeFrame()
            } else if (viewModel.tryStartCapture()) {
                val currentMirrorMode = state.isMirrored
                imageCapture.takePicture(
                    captureExecutor,
                    object : ImageCapture.OnImageCapturedCallback() {
                        override fun onCaptureSuccess(imageProxy: ImageProxy) {
                            try {
                                val transformedBitmap = decodeAndTransformProxy(
                                    imageProxy = imageProxy,
                                    mirrorHorizontally = currentMirrorMode
                                )
                                viewModel.freezeFrame(transformedBitmap)
                            } catch (e: Exception) {
                                viewModel.cancelCapture("获取图像失败: ${e.localizedMessage}")
                            } finally {
                                imageProxy.close()
                            }
                        }

                        override fun onError(exception: ImageCaptureException) {
                            viewModel.cancelCapture("定格失败: ${exception.localizedMessage}")
                        }
                    }
                )
            }
        }
    }

    val onSaveClick = remember(context, coroutineScope, viewModel) {
        {
            lastPanelInteractionTime = System.currentTimeMillis()
            val state = latestUiState
            val bitmap = state.frozenBitmap
            if (bitmap != null && !state.isSavingPhoto) {
                viewModel.setSavingPhoto(true)
                viewModel.showMessage("正在保存照片...")
                coroutineScope.launch {
                    val (_, msg) = saveBitmapToGallery(context, bitmap)
                    viewModel.setSavingPhoto(false)
                    viewModel.showMessage(msg)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Single tap on central 2/4 area toggles bottom panel
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        val w = size.width.toFloat()
                        if (offset.x >= w * 0.25f && offset.x <= w * 0.75f) {
                            viewModel.toggleControlsVisibility()
                            lastPanelInteractionTime = System.currentTimeMillis()
                        }
                    }
                )
            }
            // Vertical Drag Gesture Handling (Left 1/4: Brightness, Right 1/4: Zoom)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val w = size.width.toFloat()
                        val edgePadding = 24.dp.toPx()
                        when {
                            offset.x in edgePadding..(w * 0.25f) -> {
                                activeDragRegion = "left"
                                isBrightnessSliding = true
                            }
                            offset.x in (w * 0.75f)..(w - edgePadding) -> {
                                activeDragRegion = "right"
                                isZoomSliding = true
                            }
                            else -> activeDragRegion = null
                        }
                    },
                    onDragEnd = {
                        if (activeDragRegion == "left") {
                            isBrightnessSliding = false
                        } else if (activeDragRegion == "right") {
                            isZoomSliding = false
                        }
                        activeDragRegion = null
                    },
                    onDragCancel = {
                        if (activeDragRegion == "left") {
                            isBrightnessSliding = false
                        } else if (activeDragRegion == "right") {
                            isZoomSliding = false
                        }
                        activeDragRegion = null
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        when (activeDragRegion) {
                            "left" -> viewModel.adjustScreenBrightness(-dragAmount * 0.0035f)
                            "right" -> viewModel.adjustZoom(-dragAmount * 0.005f)
                        }
                    }
                )
            }
            .testTag("preview_container")
    ) {
        // 1. Camera Mirror Preview
        CameraPreviewLayer(
            previewView = previewView,
            backdrop = backdrop,
            isMirrored = uiState.isMirrored
        )

        // 2. Grid Overlay
        if (uiState.isGridOn) {
            CameraGridOverlay()
        }

        // 3. Frozen Frame Still Overlay
        FrozenFrameOverlay(
            visible = uiState.isFrozen && uiState.frozenBitmap != null,
            bitmap = uiState.frozenBitmap
        )

        // 左侧 1/4 滑动屏幕亮度 HUD (中央偏左)
        AnimatedVisibility(
            visible = showBrightnessHUD,
            enter = fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(animationSpec = tween(300)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 20.dp)
        ) {
            VerticalSliderHUD(
                backdrop = backdrop,
                icon = Icons.Rounded.WbSunny,
                progress = uiState.screenBrightness,
                text = "${(uiState.screenBrightness * 100).toInt()}%"
            )
        }

        // 右侧 1/4 滑动缩放倍率 HUD (中央偏右)
        AnimatedVisibility(
            visible = showZoomHUD,
            enter = fadeIn(animationSpec = tween(150)) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(animationSpec = tween(300)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp)
        ) {
            val zoomRange = uiState.maxZoomRatio - 1.0f
            val zoomProgress = if (zoomRange > 0.001f) {
                (uiState.zoomRatio - 1.0f) / zoomRange
            } else {
                0f
            }
            VerticalSliderHUD(
                backdrop = backdrop,
                icon = Icons.Rounded.ZoomIn,
                progress = zoomProgress,
                text = String.format(Locale.US, "%.1fx", uiState.zoomRatio)
            )
        }

        // Top Guide Tip
        TopGuideTip(
            isControlsVisible = uiState.isControlsVisible,
            isFrozen = uiState.isFrozen,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp)
        )

        // 底部 Liquid Glass 界面面板 (默认隐藏，点击中央滑入，5秒自动淡出隐藏)
        MirrorBottomPanel(
            visible = uiState.isControlsVisible,
            backdrop = backdrop,
            isGridOn = uiState.isGridOn,
            isFrozen = uiState.isFrozen,
            isMirrored = uiState.isMirrored,
            isSavingPhoto = uiState.isSavingPhoto,
            canSave = uiState.isFrozen && uiState.frozenBitmap != null && !uiState.isSavingPhoto,
            onToggleGrid = {
                viewModel.toggleGrid()
                lastPanelInteractionTime = System.currentTimeMillis()
            },
            onShutterClick = onShutterClick,
            onToggleMirror = {
                viewModel.toggleMirrorMode()
                lastPanelInteractionTime = System.currentTimeMillis()
            },
            onSaveClick = onSaveClick,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp)
        )
    }
}

@Composable
private fun CameraPreviewLayer(
    previewView: PreviewView,
    backdrop: LayerBackdrop,
    isMirrored: Boolean
) {
    AndroidView(
        factory = { previewView },
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
            .graphicsLayer {
                scaleX = if (isMirrored) 1f else -1f
            }
            .testTag("camera_preview")
    )
}

@Composable
private fun FrozenFrameOverlay(
    visible: Boolean,
    bitmap: Bitmap?
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(300)),
        exit = fadeOut(animationSpec = tween(300)),
        modifier = Modifier.fillMaxSize()
    ) {
        bitmap?.let { bmp ->
            val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Frozen Look",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 28.dp)
                        .shadow(4.dp, RoundedCornerShape(20.dp))
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color.Red, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "画面已定格",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopGuideTip(
    isControlsVisible: Boolean,
    isFrozen: Boolean,
    modifier: Modifier = Modifier
) {
    var showInstructions by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(3500)
        showInstructions = false
    }
    AnimatedVisibility(
        visible = showInstructions && !isControlsVisible && !isFrozen,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .shadow(4.dp, RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "点击中央显示面板 | 左侧滑动亮度 / 右侧滑动变焦",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun MirrorBottomPanel(
    visible: Boolean,
    backdrop: Backdrop,
    isGridOn: Boolean,
    isFrozen: Boolean,
    isMirrored: Boolean,
    isSavingPhoto: Boolean,
    canSave: Boolean,
    onToggleGrid: () -> Unit,
    onShutterClick: () -> Unit,
    onToggleMirror: () -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidGlassBox(
                backdrop = backdrop,
                cornerRadius = 32.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("controls_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. 网格开关
                    MirrorIconButton(
                        icon = Icons.Rounded.Grid3x3,
                        contentDescription = stringResource(R.string.control_grid),
                        isSelected = isGridOn,
                        onClick = onToggleGrid,
                        label = "网格"
                    )

                    // 2. 中央快门 / 定格按钮
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .shadow(6.dp, CircleShape)
                                .background(
                                    color = if (isFrozen) Color(0xFFE53935) else MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                )
                                .clickable(onClick = onShutterClick)
                                .testTag("shutter_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isFrozen) Icons.Rounded.PlayArrow else Icons.Rounded.Camera,
                                contentDescription = if (isFrozen) "恢复" else "定格",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isFrozen) "恢复" else "定格",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }

                    // 3. 镜像 / 真实
                    MirrorIconButton(
                        icon = Icons.Rounded.Compare,
                        contentDescription = stringResource(R.string.control_flip),
                        isSelected = !isMirrored,
                        onClick = onToggleMirror,
                        label = if (isMirrored) "镜像" else "真实"
                    )

                    // 4. 保存
                    MirrorIconButton(
                        icon = Icons.Rounded.SaveAlt,
                        contentDescription = "保存照片",
                        isSelected = isSavingPhoto,
                        enabled = canSave,
                        onClick = onSaveClick,
                        label = "保存"
                    )
                }
            }
        }
    }
}

private fun decodeAndTransformProxy(
    imageProxy: ImageProxy,
    mirrorHorizontally: Boolean
): Bitmap {
    val rotation = imageProxy.imageInfo.rotationDegrees
    val sourceBitmap = imageProxy.toBitmap()
    if (rotation == 0 && !mirrorHorizontally) {
        return sourceBitmap
    }
    val matrix = Matrix()
    if (rotation != 0) {
        matrix.postRotate(rotation.toFloat())
    }
    if (mirrorHorizontally) {
        matrix.postScale(-1f, 1f)
    }
    val transformedBitmap = Bitmap.createBitmap(
        sourceBitmap,
        0,
        0,
        sourceBitmap.width,
        sourceBitmap.height,
        matrix,
        true
    )
    if (transformedBitmap !== sourceBitmap) {
        sourceBitmap.recycle()
    }
    return transformedBitmap
}

private suspend fun awaitCameraProvider(context: android.content.Context): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                try {
                    continuation.resume(future.get())
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }
