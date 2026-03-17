package kdg.be.teamxiv.fourteenstreams.manager

/**
 * A platform-agnostic storage handler for overlay media files.
 * * This class defines the contract for persisting and retrieving raw byte data
 * (e.g., images or configuration blobs) associated with specific stream IDs.
 */
expect class OverlayFileStorage {

    /**
     * Persists a byte array to the local filesystem.
     *
     * @param id A unique identifier used to generate the filename.
     * @param bytes The raw data to be stored.
     * @return The resulting filename or a unique URI string to access the file later.
     * @throws IOException If the disk is full or permissions are denied.
     */
    suspend fun saveOverlay(id: Int, bytes: ByteArray): String

    /**
     * Retrieves the raw bytes of a previously saved overlay.
     *
     * @param fileName The name or URI returned by [saveOverlay].
     * @return The [ByteArray] if the file exists, or `null` if the file cannot be found.
     */
    suspend fun loadOverlay(fileName: String): ByteArray?

    /**
     * Removes an overlay file from the local storage to free up space.
     *
     * @param fileName The name of the file to be permanently deleted.
     */
    suspend fun deleteOverlay(fileName: String)
}