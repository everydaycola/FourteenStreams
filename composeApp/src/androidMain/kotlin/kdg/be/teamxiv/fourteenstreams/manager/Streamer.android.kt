package kdg.be.teamxiv.fourteenstreams.manager

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaRecorder
import android.util.Log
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
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer


private const val TAG = "AndroidStreamer";

@SuppressLint("MissingPermission")
actual class Streamer(
    private val context: Context,
    private val audioAnalyzer: AudioAnalyzer,
    private val notificationManager: NotificationManager,
) {
    private lateinit var stream: StreamBase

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
    private val videoSource = CameraXSource(context)
    private val audioSource = MicrophoneSource(MediaRecorder.AudioSource.MIC)
    private var endpoint: String = "rtmp://127.0.0.1"

    actual var isReady by mutableStateOf(false)
        private set
    actual var isStreaming by mutableStateOf(false)
        private set

    private fun configureStream(protocol: StreamingProtocol) {
        stream = when (protocol) {
            StreamingProtocol.RTMP -> RtmpStream(context, connectChecker, videoSource, audioSource)
            StreamingProtocol.SRT -> SrtStream(context, connectChecker, videoSource, audioSource)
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

    actual suspend fun prepare(endpoint: String) {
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
        stream.startPreview(openGlView)
    }

    fun stopPreview() {
        if (stream.isOnPreview) stream.stopPreview()
    }

    fun release() {
        Log.d(TAG, "Release sequence started. Current state: isOnPreview=${stream.isOnPreview}")
        try {
            if (stream.isStreaming) {
                Log.i(TAG, "Stopping active stream...")
                stream.stopStream()
            }
            if (stream.isOnPreview) {
                Log.i(TAG, "Stopping camera preview...")
                stream.stopPreview()
            }
            stream.release()
            isReady = false
            Log.d(TAG, "Streamer released successfully.")
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Lifecycle race condition: App likely closed before release finished. (Safe to ignore)", e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during streamer release", e)
        }
    }

    actual fun addOverlayFromBytes(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        overlayPosition: OverlayPosition
    ) {
        Log.i(TAG, "Adding overlay")
        val glInterface = stream.getGlInterface()
        val filter = when (overlayType) {
            OverlayType.STATIC -> ImageObjectFilterRender()
            OverlayType.GIF -> GifObjectFilterRender()
        }
        filter.setScale(38f, 20f)
        filter.setPosition(translateOverlayPosition(overlayPosition))
        if (filter is ImageObjectFilterRender) {
            val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            filter.setImage(bitmap)
        } else if (filter is GifObjectFilterRender) {
            filter.setGif(ByteArrayInputStream(imageBytes))
        }
        glInterface.addFilter(filter)
    }

    actual fun clearOverlays() {
        Log.i(TAG, "Clearing overlays")
        stream.getGlInterface().clearFilters()
    }

    fun switchCamera() {
        Log.i(TAG, "Switching camera")
        if (isStreaming) {
            notificationManager.sendNotification("Camera can not be switched while streaming.")
            return
        } else {
            if (isReady) {
                videoSource.switchCamera()
            } else {
                Log.w(TAG, "Cannot switch camera: Streamer not ready")
            }
        }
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