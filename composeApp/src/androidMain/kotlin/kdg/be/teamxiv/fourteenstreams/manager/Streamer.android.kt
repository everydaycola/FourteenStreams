package kdg.be.teamxiv.fourteenstreams.manager

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaRecorder
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pedro.common.ConnectChecker
import com.pedro.encoder.Frame
import com.pedro.encoder.input.audio.CustomAudioEffect
import com.pedro.encoder.input.audio.GetMicrophoneData
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.extrasources.CameraXSource
import com.pedro.library.rtmp.RtmpStream
import com.pedro.library.view.OpenGlView
import com.pedro.library.srt.SrtStream
import kdg.be.teamxiv.fourteenstreams.data.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamOverlayManager
import kdg.be.teamxiv.fourteenstreams.manager.streamer.Streamer
import kdg.be.teamxiv.fourteenstreams.manager.streamer.StreamerContext

private const val TAG = "AndroidStreamer"

@SuppressLint("MissingPermission")
class AndroidStreamer(
    private val context: Context,
    private val streamerContext: StreamerContext,
    private val overlayManager: StreamOverlayManager,
    private val audioAnalyzer: AudioAnalyzer,
    private val notificationManager: NotificationManager,
    private val repository: SettingsRepository
) : Streamer {
    //lateinit var stream: StreamBase
    private var currentPreviewView: OpenGlView? = null
    override var streamingProtocol = StreamingProtocol.RTMP
    private var endpoint: String = "rtmp://127.0.0.1"
    override var isReady = streamerContext.isReady
    override var isStreaming = streamerContext.isStreaming
    var isPreviewing by mutableStateOf(false)
        private set

    override var bitrate: Long = 0


    init {
        streamerContext.scope.launch {
            repository.selectedProtocol.collect { protocolName ->
                val newProtocol = StreamingProtocol.valueOf(protocolName)
                if (streamingProtocol != newProtocol) {
                    streamingProtocol = newProtocol
                    handleHardwareRestart()
                }
            }
        }

        streamerContext.scope.launch {
            repository.currentStreamKey.collect { newKey ->
                endpoint = newKey
                Log.d(TAG, "Endpoint updated to: $endpoint")
            }
        }
    }

    override fun handleHardwareRestart() {
        val currentStream = streamerContext.stream
        val wasStreaming = isStreaming.value
        val wasReady = isReady.value
        val wasInPreview = currentStream?.isOnPreview ?: false

        if (wasReady || wasStreaming) {
            streamerContext.scope.launch {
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
            streamerContext.scope.launch {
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



    private fun configureStream(protocol: StreamingProtocol) {
        if (streamerContext.stream != null) {
            try {
                if (streamerContext.stream?.isOnPreview == true) streamerContext.stream?.stopPreview()
                streamerContext.stream?.release()
            } catch (e: Exception) {
                Log.e(TAG, "Error releasing old stream: ${e.message}")
            }
        }

        streamerContext.videoSource = CameraXSource(context)
        streamerContext.audioSource = MicrophoneSource(MediaRecorder.AudioSource.MIC)

        streamerContext.stream = when (protocol) {
            StreamingProtocol.RTMP -> RtmpStream(
                context,
                connectChecker,
                streamerContext.videoSource!!,
                streamerContext.audioSource!!
            )

            StreamingProtocol.SRT -> SrtStream(
                context,
                connectChecker,
                streamerContext.videoSource!!,
                streamerContext.audioSource!!
            )
        }
    }

    override suspend fun startStreaming() {
        try {
            streamerContext.stream?.startStream(endpoint)
            streamerContext.startTime = System.currentTimeMillis()
        } catch (e: Exception) {
            Log.e(TAG, "Streaming failure: ${e.message}")
            isStreaming.value = false
            notificationManager.sendNotification("Invalid streaming configuration.")
        }
    }

    override suspend fun stopStreaming() {
        if (streamerContext.stream?.isStreaming == true) {
            streamerContext.stream?.stopStream()
            streamerContext.audioSource?.start(microphoneDataListener)
        }
        isStreaming.value = false
    }

    override suspend fun prepare(endpoint: String) {
        this.endpoint = endpoint
        configureStream(streamingProtocol)

        val configureVideo = streamerContext.stream?.prepareVideo(streamerContext.videoWidth, streamerContext.videoHeight, 2000000, 30) ?: false
        val configureAudio = streamerContext.stream?.prepareAudio(44100, true, 128000) ?: false

        if (configureAudio && configureVideo) {
            streamerContext.audioSource?.setAudioEffect(analyzerEffect)
            streamerContext.audioSource?.start(microphoneDataListener)
            streamerContext.stream?.getGlInterface()?.autoHandleOrientation = true
            isReady.value = true
            overlayManager.reapplyOverlays()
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
            streamerContext.stream?.startPreview(openGlView)
            isPreviewing = true
            overlayManager.reapplyOverlays()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start preview: ${e.message}")
        }
    }

    fun release() {
        try {
            isReady.value = false
            if (streamerContext.stream != null) {
                if (streamerContext.stream?.isStreaming == true) streamerContext.stream?.stopStream()
                if (streamerContext.stream?.isOnPreview == true) streamerContext.stream?.stopPreview()
                streamerContext.stream?.release()
            }
            streamerContext.videoSource = null
            streamerContext.audioSource = null
            currentPreviewView = null
            isPreviewing = false
        } catch (e: Exception) {
            Log.e(TAG, "Error during full release", e)
        }
    }

    override fun stopPreview() {
        try {
            if (streamerContext.stream != null && streamerContext.stream?.isOnPreview == true) {
                streamerContext.stream?.stopPreview()
            }
            currentPreviewView = null
            isPreviewing = false
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping preview", e)
        }
    }
}