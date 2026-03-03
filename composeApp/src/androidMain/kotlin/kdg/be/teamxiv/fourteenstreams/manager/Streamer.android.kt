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
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer


private val TAG = "AndroidStreamer";

@SuppressLint("MissingPermission")
actual class Streamer(
    private val context: Context,
    private val audioAnalyzer: AudioAnalyzer,
    private val notificationManager: NotificationManager,
) {
    private lateinit var stream: StreamBase
    private var currentGLView: OpenGlView? = null
    private var currentOverlayBytes: ByteArray? = null
    private var currentOverlayType: OverlayType? = null
    //TODO: Changeable in settings
    private var streamingProtocol = StreamingProtocol.RTMP
    private val connectChecker = object : ConnectChecker {
        override fun onConnectionStarted(url: String) {}
        override fun onConnectionSuccess() {
            isStreaming = true
        }

        override fun onConnectionFailed(reason: String) {
            notificationManager.sendNotification("Streaming failed: " + reason)
            isStreaming = false
        }

        override fun onNewBitrate(bitrate: Long) {}
        override fun onDisconnect() {
            isStreaming = false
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
    private var videoSource = CameraXSource(context)
    private var audioSource = MicrophoneSource(MediaRecorder.AudioSource.MIC)
    private var endpoint: String = "rtmp://127.0.0.1"

    actual var isReady by mutableStateOf(false)
        private set
    actual var isStreaming by mutableStateOf(false)
        private set

    actual fun setVideoDevice(deviceId: String) {
        if (isStreaming) return
        val cameraSelector = CameraSelector.Builder()
            .addCameraFilter { cameraInfos ->
                cameraInfos.filter { it.toString().contains("id=$deviceId") }
            }
            .build()

        videoSource = CameraXSource(context)
        refreshStream()
    }

    private fun refreshStream() {
        if (::stream.isInitialized) {
            stream.stopPreview()
            stream.release()
        }
        videoSource = CameraXSource(context)
        configureStream(streamingProtocol)

        val videoPrepared = stream.prepareVideo(1280, 720, 2000000, 30)
        val audioPrepared = stream.prepareAudio(44100, true, 128000)

        if (videoPrepared && audioPrepared) {
            stream.getGlInterface().autoHandleOrientation = true
            audioSource.setAudioEffect(analyzerEffect)
            currentOverlayBytes?.let { bytes ->
                currentOverlayType?.let { type ->
                    applyOverlayInternal(bytes, type)
                }
            }
            currentGLView?.let { view ->
                stream.startPreview(view)
            }
        }
    }

    actual fun setAudioDevice(deviceId: String) {
        if (isStreaming) return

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
            audioSource.setPreferredDevice(it)
        }

        if (::stream.isInitialized) {
            refreshStream()
        }
    }

    private fun configureStream(protocol: StreamingProtocol) {
        when (protocol) {
            StreamingProtocol.RTMP -> stream =
                RtmpStream(context, connectChecker, videoSource, audioSource)

            StreamingProtocol.SRT -> stream =
                SrtStream(context, connectChecker, videoSource, audioSource)
        }
    }

    actual suspend fun startStreaming() {
        try {
            stream.startStream(endpoint)
        } catch (e: Exception) {
            Log.e(TAG, "Streaming failure:${e.message}")
            isStreaming = false
            notificationManager.sendNotification("Invalid streaming configuration.")
        }
    }

    actual suspend fun stopStreaming() {
        if (stream.isStreaming) {
            stream.stopStream()
            audioSource.start(microphoneDataListener)
        }
        isStreaming = false
    }

    actual suspend fun prepare(
        endpoint: String
    ) {
        this.endpoint = endpoint
        configureStream(streamingProtocol)
        val configureVideo = stream.prepareVideo(1280, 720, 2000000, 30)
        val configureAudio = stream.prepareAudio(44100, true, 128000)

        if (configureAudio && configureVideo) {
            audioSource.setAudioEffect(analyzerEffect)
            audioSource.start(microphoneDataListener)
            stream.getGlInterface().autoHandleOrientation = true

            isReady = true
        }
    }

    actual fun setStreamEndpoint(uriString: String) {
        this.endpoint = uriString
    }

    fun startPreview(openGlView: OpenGlView) {
        currentGLView = openGlView
        stream.startPreview(openGlView)
    }

    fun release() {
        stream.stopPreview()
        stream.release()
    }

    actual fun setOverlayFromBytes(imageBytes: ByteArray, overlayType: OverlayType) {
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

    fun switchCamera() {
        if (isStreaming) {
            notificationManager.sendNotification("Camera can not be switched while streaming.")
            return
        } else {
            videoSource.switchCamera()
        }

    }
}