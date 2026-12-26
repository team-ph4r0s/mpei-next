@file:OptIn(ExperimentalForeignApi::class)

package kekmech.ru.shared.bars

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlin.concurrent.Volatile
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.AVFoundation.AVAuthorizationStatusAuthorized
import platform.AVFoundation.AVAuthorizationStatusNotDetermined
import platform.AVFoundation.AVCaptureConnection
import platform.AVFoundation.AVCaptureDevice
import platform.AVFoundation.AVCaptureDeviceInput
import platform.AVFoundation.AVCaptureMetadataOutput
import platform.AVFoundation.AVCaptureMetadataOutputObjectsDelegateProtocol
import platform.AVFoundation.AVCaptureOutput
import platform.AVFoundation.AVCaptureSession
import platform.AVFoundation.AVCaptureVideoPreviewLayer
import platform.AVFoundation.AVLayerVideoGravityResizeAspectFill
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataMachineReadableCodeObject
import platform.AVFoundation.AVMetadataObjectTypeQRCode
import platform.AVFoundation.authorizationStatusForMediaType
import platform.AVFoundation.requestAccessForMediaType
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.timeIntervalSince1970
import platform.QuartzCore.CATransaction
import platform.UIKit.UIColor
import platform.UIKit.UIView
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_queue_create

private const val CAPTURE_QUEUE_LABEL = "ru.mpei.hub.qr.capture"
private const val DUPLICATE_SCAN_THROTTLE_SECONDS = 1.5
private const val MIN_SCAN_INTERVAL_SECONDS = 0.5

/**
 * iOS implementation of [QrScannerView] backed by AVFoundation.
 *
 * Safely handles Simulator environments (no rear camera), denied/restricted permissions,
 * and session configuration failures by invoking [onManualFallbackRequired] instead of crashing.
 * Starts/stops [AVCaptureSession] on a serial background queue, delivers metadata delegate
 * callbacks on [dispatch_get_main_queue], and throttles duplicate scans.
 */
@Composable
public actual fun QrScannerView(
    onCodeScanned: (String) -> Unit,
    onManualFallbackRequired: () -> Unit,
    modifier: Modifier,
) {
    val latestOnCodeScanned by rememberUpdatedState(onCodeScanned)
    val latestOnManualFallbackRequired by rememberUpdatedState(onManualFallbackRequired)

    val controller = remember {
        QrCaptureController(
            onCodeScanned = { payload -> latestOnCodeScanned(payload) },
            onManualFallbackRequired = { latestOnManualFallbackRequired() },
        )
    }

    DisposableEffect(controller) {
        controller.start()
        onDispose {
            controller.dispose()
        }
    }

    UIKitView(
        factory = { controller.previewContainer },
        modifier = modifier,
        onRelease = { controller.dispose() },
    )
}

private class QrCaptureController(
    private val onCodeScanned: (String) -> Unit,
    private val onManualFallbackRequired: () -> Unit,
) {
    private val session = AVCaptureSession()
    private val captureQueue = dispatch_queue_create(label = CAPTURE_QUEUE_LABEL, attr = null)
    private val previewLayer = AVCaptureVideoPreviewLayer.layerWithSession(session).apply {
        videoGravity = AVLayerVideoGravityResizeAspectFill
    }

    // Strongly retained because AVCaptureMetadataOutput.metadataObjectsDelegate is a weak ObjC ref.
    private val metadataDelegate = QrMetadataDelegate(
        onPayload = { payload ->
            if (!disposed) {
                onCodeScanned(payload)
            }
        },
    )

    private var metadataOutput: AVCaptureMetadataOutput? = null
    private var started = false
    private var configured = false
    @Volatile
    private var disposed = false
    private var fallbackNotified = false

    val previewContainer: QrPreviewContainerView = QrPreviewContainerView(previewLayer)

    fun start() {
        if (disposed || started) return
        started = true

        val videoType = AVMediaTypeVideo ?: run {
            notifyFallback()
            return
        }

        // Check device availability before prompting for permission (avoids prompts on Simulator).
        if (AVCaptureDevice.defaultDeviceWithMediaType(videoType) == null) {
            notifyFallback()
            return
        }

        when (AVCaptureDevice.authorizationStatusForMediaType(videoType)) {
            AVAuthorizationStatusAuthorized -> configureAndStart(videoType)
            AVAuthorizationStatusNotDetermined -> {
                AVCaptureDevice.requestAccessForMediaType(videoType) { granted ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (disposed) return@dispatch_async
                        if (granted) {
                            configureAndStart(videoType)
                        } else {
                            notifyFallback()
                        }
                    }
                }
            }
            else -> notifyFallback()
        }
    }

    fun dispose() {
        if (disposed) return
        disposed = true

        metadataOutput?.setMetadataObjectsDelegate(objectsDelegate = null, queue = null)
        metadataOutput = null
        previewLayer.session = null

        val sessionToStop = session
        dispatch_async(captureQueue) {
            if (sessionToStop.running) {
                sessionToStop.stopRunning()
            }
        }
    }

    private fun configureAndStart(videoType: String) {
        if (disposed) return
        if (!configured) {
            if (!configureSession(videoType)) {
                notifyFallback()
                return
            }
            configured = true
        }

        val sessionToStart = session
        dispatch_async(captureQueue) {
            if (disposed) return@dispatch_async
            if (!sessionToStart.running) {
                sessionToStart.startRunning()
            }
        }
    }

    private fun configureSession(videoType: String): Boolean {
        val device = AVCaptureDevice.defaultDeviceWithMediaType(videoType) ?: return false
        val qrType = AVMetadataObjectTypeQRCode ?: return false

        val deviceInput = createDeviceInput(device) ?: return false
        val output = AVCaptureMetadataOutput()

        var inputAdded = false
        var outputAdded = false

        session.beginConfiguration()
        try {
            if (session.canAddInput(deviceInput)) {
                session.addInput(deviceInput)
                inputAdded = true
            }
            if (inputAdded && session.canAddOutput(output)) {
                session.addOutput(output)
                outputAdded = true
            }
        } finally {
            session.commitConfiguration()
        }

        if (!inputAdded || !outputAdded) return false
        if (!output.availableMetadataObjectTypes.contains(qrType)) return false

        output.metadataObjectTypes = listOf(qrType)
        output.setMetadataObjectsDelegate(
            objectsDelegate = metadataDelegate,
            queue = dispatch_get_main_queue(),
        )
        metadataOutput = output
        return true
    }

    @OptIn(BetaInteropApi::class)
    private fun createDeviceInput(device: AVCaptureDevice): AVCaptureDeviceInput? = memScoped {
        val errorPtr = alloc<ObjCObjectVar<NSError?>>()
        val input = AVCaptureDeviceInput.deviceInputWithDevice(device = device, error = errorPtr.ptr)
        if (errorPtr.value != null) null else input
    }

    private fun notifyFallback() {
        if (disposed || fallbackNotified) return
        fallbackNotified = true
        dispatch_async(dispatch_get_main_queue()) {
            if (!disposed) {
                onManualFallbackRequired()
            }
        }
    }
}

private class QrPreviewContainerView(
    private val previewLayer: AVCaptureVideoPreviewLayer,
) : UIView(frame = CGRectMake(x = 0.0, y = 0.0, width = 0.0, height = 0.0)) {

    init {
        backgroundColor = UIColor.blackColor
        clipsToBounds = true
        layer.addSublayer(previewLayer)
    }

    override fun layoutSubviews() {
        super.layoutSubviews()
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        previewLayer.frame = bounds
        CATransaction.commit()
    }
}

private class QrMetadataDelegate(
    private val onPayload: (String) -> Unit,
) : NSObject(), AVCaptureMetadataOutputObjectsDelegateProtocol {

    private var lastPayload: String? = null
    private var lastEmitSeconds: Double = 0.0

    override fun captureOutput(
        output: AVCaptureOutput,
        didOutputMetadataObjects: List<*>,
        fromConnection: AVCaptureConnection,
    ) {
        val payload = didOutputMetadataObjects
            .asSequence()
            .filterIsInstance<AVMetadataMachineReadableCodeObject>()
            .mapNotNull { it.stringValue }
            .firstOrNull { it.isNotBlank() }
            ?: return

        val nowSeconds = NSDate().timeIntervalSince1970
        val elapsedSeconds = nowSeconds - lastEmitSeconds
        val isRapidRepeat = elapsedSeconds < MIN_SCAN_INTERVAL_SECONDS
        val isDuplicateRepeat = payload == lastPayload && elapsedSeconds < DUPLICATE_SCAN_THROTTLE_SECONDS
        if (isRapidRepeat || isDuplicateRepeat) return

        lastPayload = payload
        lastEmitSeconds = nowSeconds
        onPayload(payload)
    }
}
