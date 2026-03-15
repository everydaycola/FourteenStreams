package kdg.be.teamxiv.fourteenstreams.manager

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRecorder
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pedro.common.ConnectChecker
import com.pedro.encoder.Frame
import com.pedro.encoder.input.audio.CustomAudioEffect
import com.pedro.encoder.input.audio.GetMicrophoneData
import com.pedro.encoder.input.gl.render.filters.`object`.GifObjectFilterRender
import com.pedro.encoder.input.gl.render.filters.`object`.ImageObjectFilterRender
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.extrasources.CameraXSource
import com.pedro.library.rtmp.RtmpStream
import com.pedro.library.view.OpenGlView
import com.pedro.encoder.utils.gl.TranslateTo
import com.pedro.library.base.StreamBase
import com.pedro.library.srt.SrtStream
import kdg.be.teamxiv.fourteenstreams.data.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import android.graphics.Matrix
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.ExifInterface
import android.opengl.GLES20
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import androidx.core.graphics.createBitmap
import kotlin.math.roundToInt

private const val TAG = "AndroidStreamer"

@SuppressLint("MissingPermission")
class AndroidStreamer(
    private val context: Context,
    private val audioAnalyzer: AudioAnalyzer,
    private val notificationManager: NotificationManager,
    private val repository: SettingsRepository
) : Streamer {
    private lateinit var stream: StreamBase
    private var scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var currentOverlayBytes: ByteArray? = null
    private var currentOverlayType: OverlayType? = null
    private var currentGLView: OpenGlView? = null

    private var videoSource: CameraXSource? = null
    private var audioSource: MicrophoneSource? = null

    private var currentPreviewView: OpenGlView? = null
    private val appliedOverlays = mutableListOf<OverlayLayer>()

    override var streamingProtocol = StreamingProtocol.RTMP
    private var endpoint: String = "rtmp://127.0.0.1"
    override var isReady = MutableStateFlow(false)
    override var isStreaming = MutableStateFlow(false)
    var isPreviewing by mutableStateOf(false)
        private set

    override var bitrate: Long = 0
    var startTime: Long = 0

    private var videoWidth = 1280
    private var videoHeight = 720

    init {
        scope.launch {
            repository.selectedProtocol.collect { protocolName ->
                val newProtocol = StreamingProtocol.valueOf(protocolName)
                if (streamingProtocol != newProtocol) {
                    streamingProtocol = newProtocol
                    handleHardwareRestart()
                }
            }
        }

        scope.launch {
            repository.currentStreamKey.collect { newKey ->
                endpoint = newKey
                Log.d(TAG, "Endpoint updated to: $endpoint")
            }
        }
    }

    private fun handleHardwareRestart() {
        val wasStreaming = isStreaming.value
        val wasReady = isReady.value
        val wasInPreview = if (::stream.isInitialized) stream.isOnPreview else false
        if (wasReady || wasStreaming) {
            scope.launch {
                if (wasStreaming) stopStreaming()
                prepare(endpoint)
                currentPreviewView?.let { view ->
                    if (wasInPreview) startPreview(view)
                }
                if (wasStreaming) startStreaming()
            }
        }
    }

    private val connectChecker = object : ConnectChecker {
        override fun onConnectionStarted(url: String) {}
        override fun onConnectionSuccess() {
            isStreaming.value = true
        }

        override fun onConnectionFailed(reason: String) {
            scope.launch {
                notificationManager.sendNotification("Streaming failed: $reason")
            }
            isStreaming.value = false
        }

        override fun onNewBitrate(newBitrate: Long) {
            bitrate = newBitrate
        }

        override fun onDisconnect() {
            isStreaming.value = false
        }

        override fun onAuthError() {}
        override fun onAuthSuccess() {}
    }

    private val microphoneDataListener = object : GetMicrophoneData {
        override fun inputPCMData(frame: Frame) {
            val buffer = ByteBuffer.wrap(frame.buffer)
            audioAnalyzer.analyzeStereoChannels(buffer)
        }
    }

    private val analyzerEffect = object : CustomAudioEffect() {
        override fun process(pcmBuffer: ByteArray): ByteArray {
            val buffer = ByteBuffer.wrap(pcmBuffer)
            audioAnalyzer.analyzeStereoChannels(buffer)
            return pcmBuffer
        }
    }

    override fun setVideoDevice(deviceId: String) {
        if (isStreaming.value) return
        val cameraSelector = CameraSelector.Builder()
            .addCameraFilter { cameraInfos ->
                cameraInfos.filter { it.toString().contains("id=$deviceId") }
            }
            .build()

        videoSource = CameraXSource(context)
        handleHardwareRestart()
    }

    override fun setAudioDevice(deviceId: String) {
        if (isStreaming.value) return

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val selectedDevice = devices.find { it.id.toString() == deviceId }

        val sourceInt = when (selectedDevice?.type) {
            AudioDeviceInfo.TYPE_USB_DEVICE -> MediaRecorder.AudioSource.MIC
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> MediaRecorder.AudioSource.VOICE_COMMUNICATION
            else -> MediaRecorder.AudioSource.MIC
        }
        audioSource = MicrophoneSource(sourceInt)
        selectedDevice?.let {
            audioSource?.setPreferredDevice(it)
        }

        if (::stream.isInitialized) {
            handleHardwareRestart()
        }
    }

    private fun configureStream(protocol: StreamingProtocol) {
        if (::stream.isInitialized) {
            try {
                if (stream.isOnPreview) stream.stopPreview()
                stream.release()
            } catch (e: Exception) {
                Log.e(TAG, "Error releasing old stream: ${e.message}")
            }
        }

        videoSource = CameraXSource(context)
        audioSource = MicrophoneSource(MediaRecorder.AudioSource.MIC)

        stream = when (protocol) {
            StreamingProtocol.RTMP -> RtmpStream(
                context,
                connectChecker,
                videoSource!!,
                audioSource!!
            )

            StreamingProtocol.SRT -> SrtStream(
                context,
                connectChecker,
                videoSource!!,
                audioSource!!
            )
        }
    }

    override suspend fun startStreaming() {
        try {
            stream.startStream(endpoint)
            startTime = System.currentTimeMillis()
        } catch (e: Exception) {
            Log.e(TAG, "Streaming failure: ${e.message}")
            isStreaming.value = false
            notificationManager.sendNotification("Invalid streaming configuration.")
        }
    }

    override suspend fun stopStreaming() {
        if (stream.isStreaming) {
            stream.stopStream()
            audioSource?.start(microphoneDataListener)
        }
        isStreaming.value = false
    }

    override suspend fun prepare(endpoint: String) {
        this.endpoint = endpoint
        configureStream(streamingProtocol)

        val configureVideo = stream.prepareVideo(videoWidth, videoHeight, 2000000, 30)
        val configureAudio = stream.prepareAudio(44100, true, 128000)

        if (configureAudio && configureVideo) {
            audioSource?.setAudioEffect(analyzerEffect)
            audioSource?.start(microphoneDataListener)
            stream.getGlInterface().autoHandleOrientation = true
            isReady.value = true
            reapplyOverlays()
        }
    }

    override fun reapplyOverlays() {
        if (!::stream.isInitialized) {
            Log.w(TAG, "Cannot reapply overlays: stream not initialized")
            return
        }
        val glInterface = stream.getGlInterface()
        Log.i(TAG, "Reapplying ${appliedOverlays.size} overlays")
        glInterface.clearFilters()
        appliedOverlays.forEach { layer ->
            Log.d(TAG, "Re-adding filter for: ${layer.name}")
            val filter = createOverlayFilter(
                imageBytes = layer.imageBytes,
                overlayType = layer.type,
                position = translateOverlayPosition(layer.position),
                overlayPosition = layer.position
            )
            glInterface.addFilter(filter)
        }
    }

    override fun setStreamEndpoint(uriString: String) {
        this.endpoint = uriString
    }

    override fun providePreviewView() {
        //Not required inside android, mainly required for ios part.
    }

    fun startPreview(openGlView: OpenGlView) {
        currentPreviewView = openGlView
        try {
            stream.startPreview(openGlView)
            isPreviewing = true
            reapplyOverlays()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start preview: ${e.message}")
        }
    }

    fun release() {
        try {
            isReady.value = false
            if (::stream.isInitialized) {
                if (stream.isStreaming) stream.stopStream()
                if (stream.isOnPreview) stream.stopPreview()
                stream.release()
            }
            videoSource = null
            audioSource = null
            currentPreviewView = null
            isPreviewing = false
        } catch (e: Exception) {
            Log.e(TAG, "Error during full release", e)
        }
    }

    override fun addOverlayFromBytes(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        overlayPosition: OverlayPosition,
        name: String
    ) {
        Log.i(TAG, "Adding overlay: $name")
        val existing = appliedOverlays.find { it.name == name }
        if (existing != null) {
            Log.d(TAG, "Overlay $name already in appliedOverlays, skipping list addition")
        } else {
            val newId = (appliedOverlays.maxOfOrNull { it.id } ?: -1) + 1
            val newLayer = OverlayLayer(
                id = newId,
                imageBytes = imageBytes,
                type = overlayType,
                position = overlayPosition,
                name = name
            )
            appliedOverlays.add(newLayer)
        }

        if (::stream.isInitialized) {
            val filter = createOverlayFilter(
                imageBytes = imageBytes,
                overlayType = overlayType,
                position = translateOverlayPosition(overlayPosition),
                overlayPosition = overlayPosition
            )
            stream.getGlInterface().addFilter(filter)
        }
    }

    override fun getAppliedOverlays(): List<OverlayLayer> {
        return appliedOverlays.toList()
    }

    override fun clearOverlays() {
        Log.i(TAG, "Clearing overlays")
        appliedOverlays.clear()
        if (::stream.isInitialized) {
            stream.getGlInterface().clearFilters()
        }
    }

    override fun switchCamera() {
        Log.i(TAG, "Switching camera")
        if (isStreaming.value) {
            scope.launch {
                notificationManager.sendNotification("Camera cannot be switched while streaming.")
            }
        } else {
            if (isReady.value) {
                videoSource?.switchCamera()
            } else {
                Log.w(TAG, "Cannot switch camera: Streamer not ready")
            }
        }
    }

    override fun stopPreview() {
        try {
            if (::stream.isInitialized && stream.isOnPreview) {
                stream.stopPreview()
            }
            currentPreviewView = null
            isPreviewing = false
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping preview", e)
        }
    }


    override fun getDroppedAudioFrames(): Long {
        return stream.getStreamClient().getDroppedAudioFrames()
    }

    override fun getDroppedVideoFrames(): Long {
        return stream.getStreamClient().getDroppedVideoFrames()
    }

    override fun getStreamUptime(): Long {
        return System.currentTimeMillis() - startTime
    }

    private fun createOverlayFilter(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        position: TranslateTo,
        overlayPosition: OverlayPosition = OverlayPosition.CENTER
    ) = when (overlayType) {
        OverlayType.STATIC -> ImageObjectFilterRender().apply {
            val originalBitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            val rotatedBitmap = rotateBitmapIfNecessary(imageBytes, originalBitmap)

            val targetAspectRatio = videoWidth.toFloat() / videoHeight.toFloat()
            val finalBitmap = if (overlayPosition == OverlayPosition.FULL_SCREEN) {
                cropBitmapToAspectRatio(rotatedBitmap, targetAspectRatio)
            } else {
                fitBitmapToAspectRatio(rotatedBitmap, targetAspectRatio)
            }

            val scale = if (overlayPosition == OverlayPosition.FULL_SCREEN) 100f else 100f / 3f
            setScale(scale, scale)

            if (overlayPosition == OverlayPosition.FULL_SCREEN) {
                // Manually calculate center to bypass potential clamping issues in TranslateTo
                setPosition(50f - scale / 2f, 50f - scale / 2f)
            } else {
                setPosition(position)
            }
            setImage(finalBitmap)
        }

        OverlayType.GIF -> PaddedGifObjectFilterRender().apply {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)

            val width = options.outWidth
            val height = options.outHeight

            val targetAspectRatio = videoWidth.toFloat() / videoHeight.toFloat()
            val maxScale = if (overlayPosition == OverlayPosition.FULL_SCREEN) 100f else 100f / 3f
            val (scaleX, scaleY) = calculateScale(
                width,
                height,
                maxScale,
                targetAspectRatio = targetAspectRatio,
                isFill = (overlayPosition == OverlayPosition.FULL_SCREEN)
            )
            setScale(scaleX, scaleY)

            if (overlayPosition == OverlayPosition.FULL_SCREEN) {
                // Manually calculate center to bypass potential clamping issues in TranslateTo
                setPosition(50f - scaleX / 2f, 50f - scaleY / 2f)
            } else {
                setPosition(position)
            }

            setGif(ByteArrayInputStream(imageBytes))
        }
    }

    private class PaddedGifObjectFilterRender : GifObjectFilterRender() {
        override fun drawFilter() {
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
            super.drawFilter()
        }
    }

    private fun rotateBitmapIfNecessary(imageBytes: ByteArray, bitmap: Bitmap): Bitmap {
        val exifInterface = ExifInterface(ByteArrayInputStream(imageBytes))
        val orientation = exifInterface.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bitmap
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun calculateScale(
        imageWidth: Int,
        imageHeight: Int,
        maxScale: Float = 100f / 3f,
        targetAspectRatio: Float = 16f / 9f,
        isFill: Boolean = false
    ): Pair<Float, Float> {
        if (imageWidth <= 0 || imageHeight <= 0) return Pair(maxScale, maxScale)
        val imageAspectRatio = imageWidth.toFloat() / imageHeight.toFloat()

        return if (isFill) {
            if (imageAspectRatio > targetAspectRatio) {
                // Image is wider than screen, match height, scale width up (crop sides)
                Pair(maxScale * (imageAspectRatio / targetAspectRatio), maxScale)
            } else {
                // Image is narrower than screen, match width, scale height up (crop top/bottom)
                Pair(maxScale, maxScale * (targetAspectRatio / imageAspectRatio))
            }
        } else {
            if (imageAspectRatio > targetAspectRatio) {
                Pair(maxScale, maxScale * (targetAspectRatio / imageAspectRatio))
            } else {
                Pair(maxScale * (imageAspectRatio / targetAspectRatio), maxScale)
            }
        }
    }

    private fun cropBitmapToAspectRatio(
        bitmap: Bitmap,
        targetAspectRatio: Float
    ): Bitmap {
        val sourceWidth = bitmap.width
        val sourceHeight = bitmap.height
        val sourceAspectRatio = sourceWidth.toFloat() / sourceHeight.toFloat()

        var cropWidth = sourceWidth
        var cropHeight = sourceHeight
        var cropX = 0
        var cropY = 0

        if (sourceAspectRatio > targetAspectRatio) {
            // Image is wider than target, crop width
            cropWidth = (sourceHeight * targetAspectRatio).roundToInt()
            cropX = (sourceWidth - cropWidth) / 2
        } else if (sourceAspectRatio < targetAspectRatio) {
            // Image is taller than target, crop height
            cropHeight = (sourceWidth / targetAspectRatio).roundToInt()
            cropY = (sourceHeight - cropHeight) / 2
        }

        // Clamp to ensure we don't exceed dimensions due to rounding
        val finalWidth = cropWidth.coerceAtMost(sourceWidth)
        val finalHeight = cropHeight.coerceAtMost(sourceHeight)
        val finalX = cropX.coerceAtMost(sourceWidth - finalWidth).coerceAtLeast(0)
        val finalY = cropY.coerceAtMost(sourceHeight - finalHeight).coerceAtLeast(0)

        return Bitmap.createBitmap(bitmap, finalX, finalY, finalWidth, finalHeight)
    }

    fun fitBitmapToAspectRatio(
        bitmap: Bitmap,
        targetAspectRatio: Float,
        backgroundColor: Int = Color.TRANSPARENT
    ): Bitmap {
        val sourceWidth = bitmap.width
        val sourceHeight = bitmap.height
        val sourceAspectRatio = sourceWidth.toFloat() / sourceHeight.toFloat()

        var targetWidth = sourceWidth
        var targetHeight = sourceHeight
        var offsetX = 0
        var offsetY = 0

        if (sourceAspectRatio > targetAspectRatio) {
            // Image is wider than the target aspect ratio.
            // increase the height (add padding to top and bottom).
            targetWidth = sourceWidth
            targetHeight = (sourceWidth / targetAspectRatio).roundToInt()
            offsetY = (targetHeight - sourceHeight) / 2
        } else if (sourceAspectRatio < targetAspectRatio) {
            // Image is taller than the target aspect ratio.
            // increase the width (add padding to left and right).
            targetHeight = sourceHeight
            targetWidth = (sourceHeight * targetAspectRatio).roundToInt()
            offsetX = (targetWidth - sourceWidth) / 2
        }

        val config = bitmap.config ?: Bitmap.Config.ARGB_8888
        val resultBitmap = createBitmap(targetWidth, targetHeight, config)
        val canvas = Canvas(resultBitmap)

        canvas.drawColor(backgroundColor)
        canvas.drawBitmap(bitmap, offsetX.toFloat(), offsetY.toFloat(), null)

        return resultBitmap
    }


    private fun translateOverlayPosition(overlayPosition: OverlayPosition): TranslateTo {
        return when (overlayPosition) {
            OverlayPosition.TOP_LEFT -> TranslateTo.TOP_LEFT
            OverlayPosition.TOP -> TranslateTo.TOP
            OverlayPosition.TOP_RIGHT -> TranslateTo.TOP_RIGHT
            OverlayPosition.LEFT -> TranslateTo.LEFT
            OverlayPosition.CENTER -> TranslateTo.CENTER
            OverlayPosition.RIGHT -> TranslateTo.RIGHT
            OverlayPosition.BOTTOM_LEFT -> TranslateTo.BOTTOM_LEFT
            OverlayPosition.BOTTOM -> TranslateTo.BOTTOM
            OverlayPosition.BOTTOM_RIGHT -> TranslateTo.BOTTOM_RIGHT
            // this one requires extra handling in the main method.
            OverlayPosition.FULL_SCREEN -> TranslateTo.CENTER
        }
    }
}