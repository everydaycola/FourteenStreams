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
import kdg.be.teamxiv.fourteenstreams.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer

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

    private var videoSource: CameraXSource? = null
    private var audioSource: MicrophoneSource? = null

    private var currentPreviewView: OpenGlView? = null

    override var streamingProtocol = StreamingProtocol.RTMP
    private var endpoint: String = "rtmp://127.0.0.1"
    override var isReady = MutableStateFlow(false)
    override var isStreaming = MutableStateFlow(false)
    var isPreviewing by mutableStateOf(false)
        private set

    override var bitrate: Long = 0
    var startTime: Long = 0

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

    private val connectChecker = object : ConnectChecker {
        override fun onConnectionStarted(url: String) {}
        override fun onConnectionSuccess() {
            isStreaming.value = true
        }

        override fun onConnectionFailed(reason: String) {
            notificationManager.sendNotification("Streaming failed: $reason")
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
    private fun handleHardwareRestart() {
        val wasStreaming = isStreaming.value
        val wasReady = isReady.value
        val wasInPreview = if (::stream.isInitialized) stream.isOnPreview else false
        val cachedBytes = currentOverlayBytes
        val cachedType = currentOverlayType
        if (wasReady || wasStreaming) {
            scope.launch {
                if (wasStreaming) stopStreaming()
                prepare(endpoint)
                if (cachedBytes != null && cachedType != null) {
                    applyOverlayInternal(cachedBytes, cachedType)
                }
                currentPreviewView?.let { view ->
                    if (wasInPreview) startPreview(view)
                }
                if (wasStreaming) startStreaming()
            }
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

        val configureVideo = stream.prepareVideo(1280, 720, 2000000, 30)
        val configureAudio = stream.prepareAudio(44100, true, 128000)

        if (configureAudio && configureVideo) {
            audioSource?.setAudioEffect(analyzerEffect)
            audioSource?.start(microphoneDataListener)
            stream.getGlInterface().autoHandleOrientation = true
            isReady.value = true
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

    override fun setOverlayFromBytes(imageBytes: ByteArray, overlayType: OverlayType) {
        currentOverlayBytes = imageBytes
        currentOverlayType = overlayType
        applyOverlayInternal(imageBytes, overlayType)
    }

    private fun applyOverlayInternal(imageBytes: ByteArray, overlayType: OverlayType) {
        val glInterface = stream.getGlInterface()
        val filter = when (overlayType) {
            OverlayType.STATIC -> ImageObjectFilterRender()
            OverlayType.GIF -> GifObjectFilterRender()
        }
        filter.setScale(38f, 20f)
        filter.setPosition(TranslateTo.BOTTOM_RIGHT)
        if (filter is ImageObjectFilterRender) {
            val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            filter.setImage(bitmap)
        } else if (filter is GifObjectFilterRender) {
            filter.setGif(ByteArrayInputStream(imageBytes))
        }
        glInterface.setFilter(filter)
    }

    override fun switchCamera() {
        if (isStreaming.value) {
            notificationManager.sendNotification("Camera cannot be switched while streaming.")
        } else {
            videoSource?.switchCamera()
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
}