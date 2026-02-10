package kdg.be.teamxiv.fourteenstreams.manager

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.util.Size
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.thibaultbee.streampack.core.configuration.mediadescriptor.UriMediaDescriptor
import io.github.thibaultbee.streampack.core.elements.sources.audio.audiorecord.MicrophoneSourceFactory
import io.github.thibaultbee.streampack.core.elements.sources.video.camera.CameraSourceFactory
import io.github.thibaultbee.streampack.core.streamers.single.SingleStreamer
import io.github.thibaultbee.streampack.core.streamers.single.AudioConfig
import io.github.thibaultbee.streampack.core.streamers.single.VideoConfig
import kotlinx.coroutines.launch

@SuppressLint("MissingPermission")
class Streamer(
    context: Context,
) : ViewModel() {
    val streamer = SingleStreamer(context)
    var isReady = false
        private set
    var isStreaming = false
        private set

    val descriptor =
        UriMediaDescriptor("rtmp://10.0.2.2:1935/a43eb747-8784-47b8-9664-9f3fbe1e76f3.stream");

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

    suspend fun prepare() {
        streamer.setVideoConfig(videoConfig)
        streamer.setAudioConfig(audioConfig)
        streamer.setVideoSource(CameraSourceFactory())
        streamer.setAudioSource(MicrophoneSourceFactory())
        isReady = true
    }


    //Later in een interface for shared UI
    fun startStreaming() {
        viewModelScope.launch {
            streamer.open(descriptor)
            streamer.startStream()
            isStreaming = true
        }
    }
    fun stopStreaming() {
        viewModelScope.launch {
            streamer.stopStream()
            streamer.close()
            streamer.release()
            isStreaming = false
        }
    }


}