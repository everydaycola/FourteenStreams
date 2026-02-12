package kdg.be.teamxiv.fourteenstreams.manager

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.util.Size
import android.view.Surface
import androidx.annotation.RequiresPermission
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.thibaultbee.streampack.core.configuration.mediadescriptor.UriMediaDescriptor
import io.github.thibaultbee.streampack.core.elements.sources.audio.audiorecord.MicrophoneSourceFactory
import io.github.thibaultbee.streampack.core.elements.sources.video.camera.CameraSourceFactory
import io.github.thibaultbee.streampack.core.streamers.orientation.IRotationProvider
import io.github.thibaultbee.streampack.core.streamers.orientation.SensorRotationProvider
import io.github.thibaultbee.streampack.core.streamers.single.AudioConfig
import io.github.thibaultbee.streampack.core.streamers.single.SingleStreamer
import io.github.thibaultbee.streampack.core.streamers.single.VideoConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@SuppressLint("MissingPermission")
actual class Streamer(
    context: Context,
    audioAnalyzer: AudioAnalyzer,
) {
    val audioAnalyzer = audioAnalyzer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val streamer = SingleStreamer(context)
    val rotationProvider = SensorRotationProvider(context)
    actual var isReady by mutableStateOf(false)
        private set
    actual var isStreaming by mutableStateOf(false)
        private set

    var descriptor = UriMediaDescriptor("rtmp://127.0.0.1")
    val videoConfig = VideoConfig(
        startBitrate = 2000000,
        resolution = Size(1280, 720),
        fps = 30
    )

    val audioConfig = AudioConfig(
        startBitrate = 128000,
        sampleRate = 44100,
        channelConfig = AudioFormat.CHANNEL_IN_STEREO
    )


    actual suspend fun startStreaming() {
        streamer.open(descriptor)
        streamer.startStream()
        isStreaming = true
    }

    actual suspend fun stopStreaming() {
        streamer.stopStream()
        streamer.close()
        isStreaming = false
    }



    @RequiresPermission(Manifest.permission.RECORD_AUDIO)
    actual suspend fun prepare(endpoint: String) {
        streamer.setVideoConfig(videoConfig)
        streamer.setAudioConfig(audioConfig)
        streamer.setVideoSource(CameraSourceFactory())
        streamer.setAudioSource(MicrophoneSourceFactory())

        //TODO: Make something akin to this below that actually works
        /*
        streamer.OnAudioSampleListener = SingleStreamer.OnAudioSampleListener {
            override fun onAudioSample(buffer: ByteBuffer, info: MediaCodec.BufferInfo) {
                audioAnalyzer.analyzeStereoChannels(buffer)
            }
        }
         */

        streamer.setTargetRotation(Surface.ROTATION_0)
        this.descriptor = UriMediaDescriptor(endpoint)

        //Todo: This currently doesn't work.
        rotationProvider.addListener(object : IRotationProvider.Listener {
            override fun onOrientationChanged(rotation: Int) {
                scope.launch {
                    streamer.setTargetRotation(rotation)
                }
            }
        })
        isReady = true
    }

    

    actual fun setStreamEndpoint(uriString: String) {
        //Todo needs implementation once we have a viewmodel attached.
    }

}