package com.mukhammadsodikh.uz.qalam.feature.receipts

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.TorchState
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.*
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.corners
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.data.receipts.scanReceipt
import com.mukhammadsodikh.uz.qalam.domain.model.Attachment
import com.mukhammadsodikh.uz.qalam.domain.receipts.ParsedReceipt
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import com.mukhammadsodikh.uz.qalam.presentation.components.Action
import com.mukhammadsodikh.uz.qalam.presentation.components.Round
import com.mukhammadsodikh.uz.qalam.presentation.components.Tx
import com.mukhammadsodikh.uz.qalam.presentation.documents.imageRequest
import java.io.File
import kotlinx.coroutines.*

@Composable
fun Ui.ReceiptCamera(
    currency: String,
    close: () -> Unit,
    result: (Attachment, ParsedReceipt) -> Unit,
) {
    val owner = LocalLifecycleOwner.current
    val executor = remember(a) { ContextCompat.getMainExecutor(a) }
    val scope = rememberCoroutineScope()
    fun access() =
        ContextCompat.checkSelfPermission(a, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(access()) }
    var controller by remember { mutableStateOf<LifecycleCameraController?>(null) }
    var failed by remember { mutableStateOf(false) }
    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf(false) }
    var guide by remember { mutableStateOf("frameHint") }
    var hasFlash by remember { mutableStateOf(false) }
    var changingLight by remember { mutableStateOf(false) }
    fun lightOff() {
        val camera = controller ?: return
        if (hasFlash || flash || changingLight)
            runCatching { camera.enableTorch(false) }
                .onFailure { android.util.Log.w(AppConfig.name(a), "Torch shutoff failed", it) }
        changingLight = false
    }
    fun toggleLight() {
        val camera = controller ?: return
        if (!hasFlash || busy || changingLight) return
        changingLight = true
        val request = runCatching { camera.enableTorch(!flash) }.getOrNull()
        if (request == null) {
            changingLight = false
            b.notice = "torchError"
            return
        }
        request.addListener(
            {
                if (scope.isActive && camera === controller && changingLight) {
                    changingLight = false
                    if (runCatching { request.get() }.isFailure && !request.isCancelled)
                        b.notice = "torchError"
                }
            },
            executor,
        )
    }
    val request =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            granted = it
        }
    LifecycleResumeEffect(Unit, lifecycleOwner = owner) {
        granted = access()
        onPauseOrDispose { lightOff() }
    }
    LaunchedEffect(Unit) { if (!granted) request.launch(Manifest.permission.CAMERA) }
    fun leave() {
        lightOff()
        close()
    }
    BackHandler { leave() }
    fun read(uri: Uri, temp: File? = null) {
        lightOff()
        busy = true
        scope.launch {
            try {
                val (file, parsed) =
                    a.scanReceipt(uri, t.language, currency) { snapshot = it.asImageBitmap() }
                ensureActive()
                result(file, parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                b.notice = "scanError"
            } finally {
                snapshot = null
                temp?.delete()
                busy = false
            }
        }
    }
    val gallery =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            b.handoff = false
            if (uri != null) read(uri)
        }
    fun pick() {
        if (busy) return
        lightOff()
        b.handoff = true
        runCatching { gallery.launch(imageRequest()) }
            .onFailure {
                b.handoff = false
                b.notice = "error"
            }
    }
    DisposableEffect(granted, owner) {
        var active = true
        val torchObserver = Observer<Int> { value -> if (active) flash = value == TorchState.ON }
        val analyzer = java.util.concurrent.Executors.newSingleThreadExecutor()
        val camera = if (granted) runCatching { LifecycleCameraController(a) }.getOrNull() else null
        failed = granted && camera == null
        if (camera != null) {
            camera.torchState.observe(owner, torchObserver)
            camera.imageCaptureFlashMode = ImageCapture.FLASH_MODE_OFF
            camera.imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
            var last = 0L
            camera.setEnabledUseCases(
                CameraController.IMAGE_CAPTURE or CameraController.IMAGE_ANALYSIS
            )
            camera.setImageAnalysisAnalyzer(analyzer) { frame ->
                try {
                    val time = android.os.SystemClock.elapsedRealtime()
                    if (time - last > 480L) {
                        last = time
                        val hint = frameHint(frame)
                        executor.execute { if (active) guide = hint }
                    }
                } finally {
                    frame.close()
                }
            }
            val init = camera.initializationFuture
            init.addListener(
                {
                    if (active)
                        runCatching {
                                init.get()
                                camera.cameraSelector =
                                    if (camera.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA))
                                        CameraSelector.DEFAULT_BACK_CAMERA
                                    else CameraSelector.DEFAULT_FRONT_CAMERA
                                try {
                                    camera.bindToLifecycle(owner)
                                } catch (_: IllegalArgumentException) {
                                    camera.clearImageAnalysisAnalyzer()
                                    camera.setEnabledUseCases(CameraController.IMAGE_CAPTURE)
                                    camera.bindToLifecycle(owner)
                                }
                                controller = camera
                            }
                            .onFailure { failed = true }
                },
                executor,
            )
        }
        onDispose {
            active = false
            camera?.torchState?.removeObserver(torchObserver)
            if (camera != null && hasFlash)
                runCatching { camera.enableTorch(false) }
                    .onFailure { android.util.Log.w(AppConfig.name(a), "Torch shutoff failed", it) }
            hasFlash = false
            flash = false
            changingLight = false
            camera?.clearImageAnalysisAnalyzer()
            camera?.unbind()
            analyzer.shutdown()
            controller = null
        }
    }
    val camera = controller
    fun snap() {
        if (camera == null || busy || changingLight) return
        busy = true
        var tmp: File? = null
        runCatching {
                val f = File.createTempFile("scan-", ".jpg", a.cacheDir)
                tmp = f
                camera.takePicture(
                    ImageCapture.OutputFileOptions.Builder(f).build(),
                    executor,
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            if (scope.isActive) read(Uri.fromFile(f), f) else f.delete()
                        }

                        override fun onError(error: ImageCaptureException) {
                            f.delete()
                            if (scope.isActive) {
                                busy = false
                                b.notice = "scanError"
                            }
                        }
                    },
                )
            }
            .onFailure {
                tmp?.delete()
                busy = false
                b.notice = "scanError"
            }
    }
    val night = Color(0xFF101A32)
    Column(
        Modifier.fillMaxSize().clip(corners).background(night).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { leave() }) {
                Glyph("x", Color.White, 24, t("close"))
            }
            Tx(t("receipt"), 17, true, Color.White, Modifier.weight(1f), lines = 2, center = true)
            IconToggleButton(
                checked = flash,
                onCheckedChange = { toggleLight() },
                enabled = hasFlash && !busy && !changingLight,
                modifier =
                    Modifier.background(
                        if (flash) Color(0x33FFAC68) else Color.Transparent,
                        CircleShape,
                    ),
            ) {
                Glyph(
                    if (flash) "flash" else "flashoff",
                    if (!hasFlash) Color.Gray else if (flash) Color(0xFFFFAC68) else Color.White,
                    24,
                    t("flash"),
                )
            }
        }
        Box(
            Modifier.fillMaxWidth().weight(1f).clip(mid).background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (camera != null && !failed) {
                AndroidView(
                    factory = { context ->
                        PreviewView(context).also {
                            it.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            it.scaleType = PreviewView.ScaleType.FILL_CENTER
                            val view = it
                            // CameraX can bind only once the preview has a viewport.
                            view.previewStreamState.observe(owner) { state ->
                                if (controller === camera) {
                                    hasFlash =
                                        state == PreviewView.StreamState.STREAMING &&
                                            camera.cameraInfo?.hasFlashUnit() == true
                                }
                            }
                            runCatching { view.controller = camera }
                                .recoverCatching {
                                    camera.clearImageAnalysisAnalyzer()
                                    camera.setEnabledUseCases(CameraController.IMAGE_CAPTURE)
                                    view.controller = camera
                                }
                                .onFailure { failed = true }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { view ->
                        view.previewStreamState.removeObservers(owner)
                        view.controller = null
                    },
                )
                Canvas(Modifier.fillMaxSize().padding(20.dp)) {
                    val len = minOf(28.dp.toPx(), size.minDimension * .22f)
                    for (x in listOf(0f, size.width)) for (y in listOf(0f, size.height)) {
                        val point = Offset(x, y)
                        val tint = Color(0xFFFFCA91)
                        drawLine(
                            tint,
                            point,
                            Offset(if (x == 0f) len else x - len, y),
                            3.dp.toPx(),
                            StrokeCap.Round,
                        )
                        drawLine(
                            tint,
                            point,
                            Offset(x, if (y == 0f) len else y - len),
                            3.dp.toPx(),
                            StrokeCap.Round,
                        )
                    }
                }
            } else if (!granted || failed) {
                Column(
                    Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Tx(t(if (failed) "cameraError" else "allowCamera"), 15, true, Color.White)
                    if (!granted)
                        Action("cameraAccess") {
                            if (a.shouldShowRequestPermissionRationale(Manifest.permission.CAMERA))
                                request.launch(Manifest.permission.CAMERA)
                            else
                                runCatching {
                                        a.startActivity(
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.parse("package:${a.packageName}"),
                                            )
                                        )
                                    }
                                    .onFailure { b.notice = "error" }
                        }
                    Action("gallery", secondary = true) { pick() }
                }
            } else CircularProgressIndicator()
            if (busy) {
                val still = snapshot
                Box(
                    Modifier.fillMaxSize()
                        .background(if (still != null) night else Color.Black.copy(.35f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (still == null) CircularProgressIndicator(color = Color.White)
                    else {
                        Image(
                            still,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        )
                        if (p.animate) {
                            val loop = rememberInfiniteTransition(label = "scan")
                            val beam =
                                loop.animateFloat(
                                    0f,
                                    1f,
                                    infiniteRepeatable(tween(1180), RepeatMode.Reverse),
                                    label = "beam",
                                )
                            Canvas(Modifier.fillMaxSize()) {
                                val y = size.height * beam.value
                                val tint = Color(0xFF31D6B2)
                                val depth = 46.dp.toPx()
                                drawRect(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Transparent,
                                            tint.copy(.34f),
                                            Color.Transparent,
                                        ),
                                        startY = y - depth,
                                        endY = y + depth,
                                    )
                                )
                                drawLine(tint, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                            }
                        }
                    }
                }
            }
        }
        Tx(
            t(if (busy) "reading" else guide),
            13,
            c = Color.White,
            m = Modifier.padding(8.dp),
            lines = 2,
            center = true,
        )
        Row(
            Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(enabled = !busy, onClick = { pick() }) {
                Glyph("image", Color.White, 24, t("gallery"))
            }
            val label = t("capture")
            Box(
                Modifier.size(68.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color.White, CircleShape)
                    .clickable(
                        enabled = camera != null && !busy && !changingLight,
                        onClick = { snap() },
                    )
                    .semantics { contentDescription = label }
                    .padding(6.dp)
                    .background(
                        if (busy || camera == null) Color.Gray else Color.White,
                        CircleShape,
                    )
            )
            Spacer(Modifier.size(48.dp))
        }
    }
}

private fun frameHint(frame: androidx.camera.core.ImageProxy): String {
    val y = frame.planes.firstOrNull() ?: return "frameHint"
    val bytes = y.buffer
    var count = 0
    var sum = 0L
    var edges = 0
    for (j in frame.height / 6 until frame.height * 5 / 6 step 6) {
        for (i in frame.width / 5 until frame.width * 4 / 5 step 6) {
            val pos = j * y.rowStride + i * y.pixelStride
            if (pos + y.pixelStride >= bytes.limit()) continue
            val v = bytes.get(pos).toInt() and 255
            sum += v
            count++
            if (kotlin.math.abs(v - (bytes.get(pos + y.pixelStride).toInt() and 255)) > 24) edges++
        }
    }
    return when {
        count == 0 -> "frameHint"
        sum / count < 68 -> "focusLight"
        edges * 180 < count -> "focusBlur"
        else -> "frameHint"
    }
}
