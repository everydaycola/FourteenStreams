package kdg.be.teamxiv.fourteenstreams.manager

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.pedro.common.ConnectChecker
import com.pedro.encoder.Frame
import com.pedro.library.rtmp.RtmpStream
import com.pedro.encoder.input.audio.GetMicrophoneData
import com.pedro.library.view.OpenGlView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.nio.ByteBuffer

@SuppressLint("MissingPermission")
actual class Streamer(
    context: Context,
    private val audioAnalyzer: AudioAnalyzer
) {
    private val connectChecker = object : ConnectChecker {
        override fun onConnectionStarted(url: String) {}
        override fun onConnectionSuccess() { isStreaming = true }
        override fun onConnectionFailed(reason: String) { isStreaming = false }
        override fun onNewBitrate(bitrate: Long) {}
        override fun onDisconnect() { isStreaming = false }
        override fun onAuthError() {}
        override fun onAuthSuccess() {}
    }
    private val microphoneDataListener = object : GetMicrophoneData {
        override fun inputPCMData(frame: Frame) {
            val buffer = ByteBuffer.wrap(frame.buffer)
            audioAnalyzer.analyzeStereoChannels(buffer)
        }
    }
    private val rtmpStream = RtmpStream(context, connectChecker)
    private var endpoint: String = "rtmp://127.0.0.1"

    actual var isReady by mutableStateOf(false)
        private set
    actual var isStreaming by mutableStateOf(false)
        private set


    actual suspend fun startStreaming() {
        if (isReady) {
            rtmpStream.startStream(endpoint)
            rtmpStream.audioSource.start(microphoneDataListener)
        }
    }

    actual suspend fun stopStreaming() {
        if (rtmpStream.isStreaming) {
            rtmpStream.stopStream()
        }
        isStreaming = false
    }

    actual suspend fun prepare(endpoint: String) {
        this.endpoint = endpoint
        val configureVideo = rtmpStream.prepareVideo(1280, 720, 2000000, 30)
        val configureAudio = rtmpStream.prepareAudio(44100, true, 128000)

        if (configureAudio && configureVideo) {
            rtmpStream.audioSource.start(microphoneDataListener)

            rtmpStream.getGlInterface().autoHandleOrientation = true

            isReady = true
        }
    }

    actual fun setStreamEndpoint(uriString: String) {
        this.endpoint = uriString
    }

    fun startPreview(openGlView: OpenGlView) {
        rtmpStream.startPreview(openGlView)
    }
    fun release() {
        rtmpStream.stopPreview()
        rtmpStream.release()
    }

}