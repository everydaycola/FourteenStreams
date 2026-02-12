package kdg.be.teamxiv.fourteenstreams.manager

expect class Streamer {
    var isReady: Boolean
        private set
    var isStreaming: Boolean
        private set

    suspend fun startStreaming()
    suspend fun stopStreaming()
    suspend fun prepare(endpoint: String)
    fun setStreamEndpoint(uriString : String)
}