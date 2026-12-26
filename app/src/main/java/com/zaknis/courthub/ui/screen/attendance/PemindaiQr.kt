package com.zaknis.courthub.ui.screen.attendance

import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.Closeable

private val UKURAN_BINGKAI = 260.dp

/**
 * Preview kamera yang membaca QR.
 *
 * @param isAktif false = berhenti membaca, preview tetap tampil.
 * @param onSenterTersedia dipanggil setelah kamera siap.
 * @param onQr isi semua QR yang terlihat dalam satu frame.
 */
@Composable
fun PemindaiQr(
    isAktif: Boolean,
    isSenterNyala: Boolean,
    onSenterTersedia: (Boolean) -> Unit,
    onKameraGagal: () -> Unit,
    onQr: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val onQrTerbaru by rememberUpdatedState(onQr)
    val onSenterTerbaru by rememberUpdatedState(onSenterTersedia)
    val onGagalTerbaru by rememberUpdatedState(onKameraGagal)
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }
    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
        }
    }

    DisposableEffect(controller, lifecycleOwner) {
        controller.bindToLifecycle(lifecycleOwner)
        controller.initializationFuture.addListener({
            // get() melempar exception kalau kamera tidak bisa dibuka.
            val siap = runCatching { controller.initializationFuture.get() }.isSuccess
            if (siap) {
                onSenterTerbaru(controller.cameraInfo?.hasFlashUnit() == true)
            } else {
                onGagalTerbaru()
            }
        }, mainExecutor)
        onDispose { controller.unbind() }
    }
    if (isAktif) {
        DisposableEffect(controller) {
            val analyzer = QrAnalyzer { onQrTerbaru(it) }
            controller.setImageAnalysisAnalyzer(mainExecutor, analyzer)
            onDispose {
                controller.clearImageAnalysisAnalyzer()
                analyzer.close()
            }
        }
    }
    LaunchedEffect(isSenterNyala) { controller.enableTorch(isSenterNyala) }

    Box(modifier) {
        AndroidView(
            factory = { PreviewView(it).apply { this.controller = controller } },
            modifier = Modifier.fillMaxSize(),
        )
        Bingkai(Modifier.fillMaxSize())
    }
}

/** Menggelapkan area di luar bingkai. QR di luar bingkai tetap terbaca. */
@Composable
private fun Bingkai(modifier: Modifier) {
    Canvas(modifier) {
        val sisi = UKURAN_BINGKAI.toPx().coerceAtMost(size.minDimension * 0.8f)
        val kotak = RoundRect(
            Rect(center - Offset(sisi / 2, sisi / 2), Size(sisi, sisi)),
            CornerRadius(16.dp.toPx()),
        )
        val lubang = Path().apply { addRoundRect(kotak) }
        clipPath(lubang, ClipOp.Difference) { drawRect(Color.Black.copy(alpha = 0.5f)) }
        drawPath(lubang, Color.White, style = Stroke(3.dp.toPx()))
    }
}

private class QrAnalyzer(
    private val onQr: (List<String>) -> Unit,
) : ImageAnalysis.Analyzer, Closeable {

    private val scanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
    )
    private var isDitutup = false

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(proxy: ImageProxy) {
        val image = proxy.image
        if (image == null || isDitutup) return proxy.close()
        scanner.process(InputImage.fromMediaImage(image, proxy.imageInfo.rotationDegrees))
            .addOnSuccessListener { hasil ->
                // Hasil bisa baru datang setelah pemindaian dihentikan.
                val isi = hasil.mapNotNull { it.rawValue }
                if (!isDitutup && isi.isNotEmpty()) onQr(isi)
            }
            // Frame berikutnya baru dikirim setelah yang ini ditutup.
            .addOnCompleteListener { proxy.close() }
    }

    override fun close() {
        isDitutup = true
        scanner.close()
    }
}
