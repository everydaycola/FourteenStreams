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
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer


private val TAG = "AndroidStreamer"

@SuppressLint("MissingPermission")
class AndroidStreamer(
    context: Context,
    private val audioAnalyzer: AudioAnalyzer,
    private val notificationManager: NotificationManager
): Streamer {
    private val connectChecker = object : ConnectChecker {
        override fun onConnectionStarted(url: String) {}
        override fun onConnectionSuccess() {
            isStreaming = true
        }

        override fun onConnectionFailed(reason: String) {
            notificationManager.sendNotification("Streaming failed: "+ reason)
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
    private val rtmpStream = RtmpStream(
        context,
        connectChecker,
        videoSource,
        audioSource
    )
    private var endpoint: String = "rtmp://127.0.0.1"

    override var isReady by mutableStateOf(false)
    override var isStreaming by mutableStateOf(false)


    override  suspend fun startStreaming() {
        try {
            rtmpStream.startStream(endpoint)
        } catch (e: Exception) {
            Log.e(TAG,"Streaming failure:${e.message}")
            isStreaming = false
            notificationManager.sendNotification("Invalid streaming configuration.")
        }
    }

    override  suspend fun stopStreaming() {
        if (rtmpStream.isStreaming) {
            rtmpStream.stopStream()
            audioSource.start(microphoneDataListener)
        }
        isStreaming = false
    }

    override  suspend fun prepare(endpoint: String) {
        this.endpoint = endpoint
        val configureVideo = rtmpStream.prepareVideo(1280, 720, 2000000, 30)
        val configureAudio = rtmpStream.prepareAudio(44100, true, 128000)

        if (configureAudio && configureVideo) {
            audioSource.setAudioEffect(analyzerEffect)
            audioSource.start(microphoneDataListener)

            rtmpStream.getGlInterface().autoHandleOrientation = true

            isReady = true
        }
    }

    override  fun setStreamEndpoint(uriString: String) {
        this.endpoint = uriString
    }

    override fun attachPreviewView(view: Any) {
        //Not required inside android, mainly required for ios part.
    }

    fun startPreview(openGlView: OpenGlView) {
        rtmpStream.startPreview(openGlView)
    }

    fun release() {
        rtmpStream.stopPreview()
        rtmpStream.release()
    }

    override  fun setOverlayFromBytes(imageBytes: ByteArray,overlayType: OverlayType) {
        val glInterface = rtmpStream.getGlInterface()
        val filter = when (overlayType) {
            OverlayType.STATIC -> ImageObjectFilterRender()
            OverlayType.GIF -> GifObjectFilterRender()
        }
        filter.setScale(38f, 20f)
        filter.setPosition(TranslateTo.TOP_RIGHT)
        if (filter is ImageObjectFilterRender) {
            val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            filter.setImage(bitmap)
        } else if (filter is GifObjectFilterRender) {
            filter.setGif(ByteArrayInputStream(imageBytes))
        }
        glInterface.setFilter(filter)
    }

    fun switchCamera(){
        if (isStreaming) {
            notificationManager.sendNotification("Camera can not be switched while streaming.")
            return
        }else{
            videoSource.switchCamera()
        }

    }
}