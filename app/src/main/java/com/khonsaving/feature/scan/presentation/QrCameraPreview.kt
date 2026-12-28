package com.khonsaving.feature.scan.presentation

import android.util.Size
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

/**
 * Xem trước camera sau và đọc mã QR từ từng khung hình. Chỉ phân tích khi [analyzing] bật, nên sau khi đã có kết quả
 * camera vẫn hiện hình nhưng không đọc thêm. Không ghi nhật ký nội dung mã.
 */
@Composable
internal fun QrCameraPreview(
    analyzing: Boolean,
    torch: Boolean,
    frame: NormalizedRect?,
    onCodes: (List<String>) -> Unit,
    onReady: (hasTorch: Boolean) -> Unit,
    onUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analyzingNow by rememberUpdatedState(analyzing)
    val frameNow by rememberUpdatedState(frame)
    val codesSink by rememberUpdatedState(onCodes)
    val readySink by rememberUpdatedState(onReady)
    val unavailableSink by rememberUpdatedState(onUnavailable)
    // TextureView để hình camera trượt cùng màn khi chuyển cảnh, thay vì lệch như SurfaceView.
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    var camera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(lifecycleOwner) {
        // Cờ huỷ cho các callback bất đồng bộ: người dùng thoát màn trước khi camera sẵn sàng thì callback cũ phải bỏ qua.
        var disposed = false
        val executor = Executors.newSingleThreadExecutor()
        val analyzer = QrAnalyzer(enabled = { analyzingNow }, frame = { frameNow }, onCodes = { codesSink(it) })
        val providerFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null
        var boundUseCases: Array<UseCase> = emptyArray()
        providerFuture.addListener(
            {
                if (disposed) return@addListener
                // ViewPort cần PreviewView đã có kích thước; đợi bố cục xong rồi mới ghép camera.
                previewView.doOnLayout {
                    if (disposed) return@doOnLayout
                    try {
                        val provider = providerFuture.get()
                        // Mã QR cần đủ độ phân giải; 720p là mức cân bằng giữa độ nét và tốc độ phân tích.
                        val resolution = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                            )
                            .build()
                        val preview = Preview.Builder().setResolutionSelector(resolution).build()
                            .also { it.surfaceProvider = previewView.surfaceProvider }
                        val analysis = ImageAnalysis.Builder()
                            .setResolutionSelector(resolution)
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { it.setAnalyzer(executor, analyzer) }
                        // Cùng một ViewPort để khung hình phân tích bị cắt đúng vùng đang hiện trên màn hình;
                        // nhờ vậy vị trí của mã trong ảnh khớp với vị trí trên khung ngắm.
                        val group = UseCaseGroup.Builder().addUseCase(preview).addUseCase(analysis)
                            .apply { previewView.viewPort?.let(::setViewPort) }
                            .build()
                        // Không gọi unbindAll(): màn quét mới có thể đã mở, chỉ được gỡ các use case của chính màn này.
                        val active = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, group)
                        boundProvider = provider
                        boundUseCases = arrayOf<UseCase>(preview, analysis)
                        camera = active
                        readySink(active.cameraInfo.hasFlashUnit())
                    } catch (_: Exception) {
                        // Máy không có camera sau hoặc camera đang bị app khác chiếm: chuyển sang chọn ảnh hoặc ghi tay.
                        if (!disposed) unavailableSink()
                    }
                }
            },
            ContextCompat.getMainExecutor(context),
        )
        onDispose {
            disposed = true
            camera = null
            boundProvider?.let { provider -> runCatching { provider.unbind(*boundUseCases) } }
            analyzer.close()
            executor.shutdown()
        }
    }

    LaunchedEffect(camera, torch) {
        camera?.takeIf { it.cameraInfo.hasFlashUnit() }?.cameraControl?.enableTorch(torch)
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

/**
 * Đọc các mã QR trong từng khung hình camera bằng ML Kit bản bundled (chỉ định dạng QR) và chỉ báo những mã có tâm nằm
 * trong khung ngắm. Báo cả khi không có mã nào trong khung (danh sách rỗng) để màn hình xoá lời nhắc cũ.
 */
private class QrAnalyzer(
    private val enabled: () -> Boolean,
    private val frame: () -> NormalizedRect?,
    private val onCodes: (List<String>) -> Unit,
) : ImageAnalysis.Analyzer {
    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build(),
    )

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val media = imageProxy.image
        if (media == null || !enabled()) {
            imageProxy.close()
            return
        }
        val rotation = imageProxy.imageInfo.rotationDegrees
        val bufferWidth = imageProxy.width
        val bufferHeight = imageProxy.height
        val crop = imageProxy.cropRect.let { IntBox(it.left, it.top, it.right, it.bottom) }
        scanner.process(InputImage.fromMediaImage(media, rotation))
            .addOnSuccessListener { codes ->
                // Khung ngắm nới thêm 8% để mã sát mép khung vẫn được nhận.
                val target = frame()?.expanded(FRAME_TOLERANCE)
                onCodes(
                    codes.mapNotNull { code ->
                        val raw = code.rawValue ?: return@mapNotNull null
                        // Chưa đo được khung ngắm thì nhận mọi mã thay vì không đọc gì.
                        if (target == null) return@mapNotNull raw
                        val box = code.boundingBox ?: return@mapNotNull null
                        val center = QrFrameGeometry.normalizedCenter(
                            IntBox(box.left, box.top, box.right, box.bottom), bufferWidth, bufferHeight, rotation, crop,
                        ) ?: return@mapNotNull raw
                        raw.takeIf { target.contains(center.first, center.second) }
                    },
                )
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() = scanner.close()

    private companion object {
        const val FRAME_TOLERANCE = 0.08f
    }
}
