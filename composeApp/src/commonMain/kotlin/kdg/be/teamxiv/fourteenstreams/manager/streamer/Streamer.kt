package kdg.be.teamxiv.fourteenstreams.manager.streamer

import kdg.be.teamxiv.fourteenstreams.domain.StreamingProtocol
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * An abstraction layer that provides streamer specific functionality.
 */
interface Streamer {
    /**
     * A state flow boolean value that represents wether the stream is configured fully for streaming.
     * */
    val isReady: MutableStateFlow<Boolean>
    /**
     * A state flow boolean value that represents wether we are currently streaming (outputting to a server)
     * */
    val isStreaming: MutableStateFlow<Boolean>
    /**
     * A value that represents the current bitrate of a livestream. When not streaming this value should be 0.
     *
     * */
    var bitrate: Long
    /*
    * A value for the currently selected streaming protocol
    *
    * @See [StreamingProtocol] for more information about the options.
    * */
    var streamingProtocol: StreamingProtocol
    /*
    * A function to start the actual livestreaming process.
    *
    * @Requires [isReady] to be true
    * */
    suspend fun startStreaming()
    /*
    * A function to top the actual livestreaming process.
    *
    * @Requires [isReady] to be true
    * @Requires [isStreaming] to be true
    * */
    suspend fun stopStreaming()
    /*
    * A function to configure the streamer
    *
    * @param endpoint The destination URL or IP address where the stream will be sent typically provided by the stream server.
    * */
    suspend fun prepare(endpoint: String)
    /*
    * A function that provides a platform specific view when not using the regular [AndroidView].
    * When using [AndroidView] this function can be left empty.
    * */
    fun providePreviewView(): Any
    /*
    * A function that stops the current preview output.
    */
    fun stopPreview()
    /*
    * A function called whenever configuration changes.
    * This function should uncouple all devices from the active session, and reconfigure the stream with for example [prepare]
    * so that it provides a fresh session we can use to stream again.
    */
    fun handleHardwareRestart()
}