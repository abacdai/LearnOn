package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.OcrUiState
import com.example.ui.components.GlassSurfaceCard
import com.example.ui.theme.AppCornerShape
import com.example.ui.theme.BucketRed
import com.example.ui.theme.BucketRedSoft
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceFillMedium
import com.example.ui.theme.TextOnOliveSecondary
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

private const val TAG = "CaptureOcrScreen"

@Composable
fun CaptureOcrScreen(
    ocrState: OcrUiState,
    onDecodeUri: suspend (Uri) -> Bitmap?,
    onExtract: (Bitmap, Float, Float, Float, Float, String) -> Unit,
    onResetOcr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sourceLabel by remember { mutableStateOf("CameraX OCR") }
    var horizontalCrop by remember { mutableStateOf(0.04f..0.96f) }
    var verticalCrop by remember { mutableStateOf(0.06f..0.94f) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = onDecodeUri(uri)
                if (bmp != null) {
                    capturedBitmap = bmp
                    sourceLabel = "Ảnh thư viện"
                    horizontalCrop = 0.04f..0.96f
                    verticalCrop = 0.06f..0.94f
                    onResetOcr()
                }
            }
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setTargetRotation(view.display?.rotation ?: Surface.ROTATION_0)
            .build()
    }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { cameraExecutor.shutdown() }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Quét ảnh & Tách thẻ",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite
                )
                Text(
                    "Tự động tách từng đơn vị kiến thức nguyên văn 100%, chạy kiểm lỗi toán học không ghi đè và mở màn hình duyệt trước khi lưu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextOnOliveSecondary
                )
            }
        }

        if (ocrState is OcrUiState.Extracting) {
            item {
                GlassSurfaceCard(fillColor = SurfaceElevated, elevation = 12.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(color = PeachChampagne)
                        Text(
                            "Đang tách thẻ nguyên văn & kiểm toán học...",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite
                        )
                        Text(
                            "Mỗi định nghĩa, công thức hoặc bài tập sẽ thành 1 thẻ riêng để bạn duyệt trước khi lưu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextOnOliveSecondary
                        )
                    }
                }
            }
            return@LazyColumn
        }

        if (ocrState is OcrUiState.Error) {
            item {
                GlassSurfaceCard(fillColor = BucketRedSoft, elevation = 6.dp) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = BucketRed)
                        Text(
                            text = ocrState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (capturedBitmap != null) {
            val bmp = capturedBitmap!!
            item {
                GlassSurfaceCard(fillColor = SurfaceElevated, elevation = 12.dp) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Khoanh vùng cần tách thẻ", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(AppCornerShape)
                                .background(PureBlack)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Ảnh chụp cần cắt",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val left = horizontalCrop.start * size.width
                                val right = horizontalCrop.endInclusive * size.width
                                val top = verticalCrop.start * size.height
                                val bottom = verticalCrop.endInclusive * size.height
                                drawRect(Color.Black.copy(alpha = 0.45f), Offset.Zero, Size(size.width, top))
                                drawRect(Color.Black.copy(alpha = 0.45f), Offset(0f, bottom), Size(size.width, size.height - bottom))
                                drawRect(
                                    color = PeachChampagne,
                                    topLeft = Offset(left, top),
                                    size = Size(right - left, bottom - top),
                                    style = Stroke(width = 2.5.dp.toPx())
                                )
                            }
                        }

                        Text("Cắt ngang (Trái – Phải)", style = MaterialTheme.typography.labelSmall, color = TextOnOliveSecondary)
                        RangeSlider(value = horizontalCrop, onValueChange = { horizontalCrop = it }, valueRange = 0f..1f)
                        Text("Cắt dọc (Trên – Dưới)", style = MaterialTheme.typography.labelSmall, color = TextOnOliveSecondary)
                        RangeSlider(value = verticalCrop, onValueChange = { verticalCrop = it }, valueRange = 0f..1f)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { capturedBitmap = null },
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PureWhite),
                                shape = AppCornerShape,
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Chụp lại")
                            }
                            Button(
                                onClick = {
                                    onExtract(
                                        bmp,
                                        horizontalCrop.start,
                                        verticalCrop.start,
                                        horizontalCrop.endInclusive,
                                        verticalCrop.endInclusive,
                                        sourceLabel
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                                shape = AppCornerShape,
                                modifier = Modifier.weight(1f).height(50.dp).testTag("ocr_extract_button")
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Tách thẻ ngay", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                if (hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(3f / 4f)
                            .clip(AppCornerShape)
                            .background(PureBlack)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    try {
                                        val cameraProvider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }
                                        cameraProvider.unbindAll()
                                        cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            imageCapture
                                        )
                                    } catch (e: Exception) {
                                        Log.e(TAG, "CameraX bind failed", e)
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val pad = 28.dp.toPx()
                            drawRect(
                                color = PeachChampagne.copy(alpha = 0.8f),
                                topLeft = Offset(pad, size.height * 0.2f),
                                size = Size(size.width - pad * 2, size.height * 0.55f),
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                } else {
                    GlassSurfaceCard(fillColor = SurfaceElevated, elevation = 10.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = PureWhite, modifier = Modifier.size(36.dp))
                            Text("Cấp quyền Camera để chụp trang vở / đề bài", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(
                                "Hoặc chọn ảnh có sẵn bằng Android Photo Picker (không cần quyền lưu trữ).",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextOnOliveSecondary
                            )
                            Button(
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                                shape = AppCornerShape,
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ocr_request_camera_button")
                            ) {
                                Text("Cấp quyền Camera", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hasCameraPermission) {
                        Button(
                            onClick = {
                                imageCapture.takePicture(
                                    cameraExecutor,
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val rawBmp = image.toBitmap()
                                            val rot = image.imageInfo.rotationDegrees.toFloat()
                                            val rotated = if (rot != 0f) {
                                                val m = Matrix().apply { postRotate(rot) }
                                                Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true)
                                            } else rawBmp
                                            image.close()
                                            ContextCompat.getMainExecutor(context).execute {
                                                capturedBitmap = rotated
                                                sourceLabel = "CameraX"
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            Log.e(TAG, "Capture error", exception)
                                        }
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PeachChampagne, contentColor = PureBlack),
                            shape = AppCornerShape,
                            modifier = Modifier.weight(1f).height(50.dp).testTag("ocr_capture_button")
                        ) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Chụp trang", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceFillMedium, contentColor = PureWhite),
                        shape = AppCornerShape,
                        modifier = Modifier.weight(1f).height(50.dp).testTag("ocr_pick_photo_button")
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Chọn ảnh")
                    }
                }
            }
        }
    }
}
