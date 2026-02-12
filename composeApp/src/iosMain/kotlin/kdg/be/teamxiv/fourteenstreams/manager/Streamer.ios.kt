package kdg.be.teamxiv.fourteenstreams.manager

actual class Streamer {
    actual var isReady: Boolean
        get() = TODO("Not yet implemented")
        set(value) {}
    actual var isStreaming: Boolean
        get() = TODO("Not yet implemented")
        set(value) {}

    actual suspend fun startStreaming() {
    }

    actual suspend fun stopStreaming() {
    }

    actual suspend fun prepare(endpoint: String) {
    }

    actual fun setStreamEndpoint(uriString: String) {
    }

}