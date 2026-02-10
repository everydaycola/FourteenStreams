package kdg.be.teamxiv.fourteenstreams.manager

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.util.Size
import androidx.annotation.RequiresPermission
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.thibaultbee.streampack.core.configuration.mediadescriptor.UriMediaDescriptor
import io.github.thibaultbee.streampack.core.elements.sources.audio.audiorecord.MicrophoneSourceFactory
import io.github.thibaultbee.streampack.core.elements.sources.video.camera.CameraSourceFactory
import io.github.thibaultbee.streampack.core.streamers.single.SingleStreamer
import io.github.thibaultbee.streampack.core.streamers.single.AudioConfig
import io.github.thibaultbee.streampack.core.streamers.single.VideoConfig

@SuppressLint("MissingPermission")
actual class Streamer(
    context: Context,
) {
    val streamer = SingleStreamer(context)
    actual var isReady by mutableStateOf(false)
        private set
    actual var isStreaming by mutableStateOf(false)
        private set

    val descriptor =
        UriMediaDescriptor("rtmp://10.0.2.2/a43eb747-8784-47b8-9664-9f3fbe1e76f3.stream")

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
    actual suspend fun prepare() {
        streamer.setVideoConfig(videoConfig)
        streamer.setAudioConfig(audioConfig)
        streamer.setVideoSource(CameraSourceFactory())
        streamer.setAudioSource(MicrophoneSourceFactory())
        isReady = true
    }

    actual fun setStreamEndpoint(uriString: String) {
        //Todo needs implementation once we have a viewmodel attached.
    }

}