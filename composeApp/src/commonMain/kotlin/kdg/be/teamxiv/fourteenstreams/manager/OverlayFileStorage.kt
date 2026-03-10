package kdg.be.teamxiv.fourteenstreams.manager

expect class OverlayFileStorage {
    suspend fun saveOverlay(id: Int, bytes: ByteArray): String
    suspend fun loadOverlay(fileName: String): ByteArray?
    suspend fun deleteOverlay(fileName: String)
}
