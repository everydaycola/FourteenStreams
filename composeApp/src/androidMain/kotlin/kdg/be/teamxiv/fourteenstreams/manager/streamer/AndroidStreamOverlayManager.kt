package kdg.be.teamxiv.fourteenstreams.manager.streamer

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.media.ExifInterface
import android.opengl.GLES20
import android.util.Log
import androidx.core.graphics.createBitmap
import com.pedro.encoder.input.gl.render.filters.`object`.GifObjectFilterRender
import com.pedro.encoder.input.gl.render.filters.`object`.ImageObjectFilterRender
import com.pedro.encoder.utils.gl.TranslateTo
import kdg.be.teamxiv.fourteenstreams.domain.OverlayLayer
import kdg.be.teamxiv.fourteenstreams.domain.OverlayPosition
import kdg.be.teamxiv.fourteenstreams.domain.OverlayType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import kotlin.math.roundToInt

private const val TAG = "AndroidStreamOverlayManager"

/**
 * Android-specific implementation of [StreamOverlayManager].
 * This class manages the visual overlays @see [OverlayType] applied to the [Streamer]'s OpenGL context.
 */
class AndroidStreamOverlayManager(
    private val streamerContext: StreamerContext
) : StreamOverlayManager {

    /**
     * Adds a new overlay to the stream.
     * It stores the overlay metadata in [streamerContext] and immediately applies the filter if a stream session is active.
     *
     * @param imageBytes The raw data of the image or GIF.
     * @param overlayType Whether the overlay is a static [OverlayType.STATIC] image or a [OverlayType.GIF].
     * @param overlayPosition The desired [OverlayPosition] on the stream canvas.
     * @param name A unique name to identify the overlay layer.
     */
    override fun addOverlayFromBytes(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        overlayPosition: OverlayPosition,
        name: String
    ) {
        val existing = streamerContext.appliedOverlays.find { it.name == name }
        if (existing != null) return

        val newId = (streamerContext.appliedOverlays.maxOfOrNull { it.id } ?: -1) + 1
        val newLayer = OverlayLayer(newId, imageBytes, overlayType, overlayPosition, name)
        streamerContext.appliedOverlays.add(newLayer)

        if (streamerContext.stream != null) {
            val filter = createOverlayFilter(
                imageBytes, overlayType, translateOverlayPosition(overlayPosition), overlayPosition
            )
            streamerContext.stream?.getGlInterface()?.addFilter(filter)
        }
    }

    /**
     * Retrieves the list of overlays currently managed by the session in [StreamerContext].
     * 
     * @See StreamerContext for more info about shared states for streaming functionality.
     *
     * @return A list of [OverlayLayer] objects.
     */
    override fun getAppliedOverlays(): List<OverlayLayer> {
        return streamerContext.appliedOverlays.toList()
    }

    /**
     * Clears all overlays from the stream session and the local session list.
     * Note: This does not affect persisted files in [kdg.be.teamxiv.fourteenstreams.manager.OverlayFileStorage].
     */
    override fun clearOverlays() {
        Log.i(TAG, "Clearing overlays")
        streamerContext.appliedOverlays.clear()
        if (streamerContext.stream != null) {
            streamerContext.stream?.getGlInterface()?.clearFilters()
        }
    }

    /**
     * Re-applies all stored overlays to the current streamer session.
     * This is typically called after a hardware restart or when a new preview/stream starts.
     */
    override fun reapplyOverlays() {
        val currentStream = streamerContext.stream
        if (currentStream == null) {
            Log.w(TAG, "Stream not initialized, skipping reapply")
            return
        }

        val glInterface = currentStream.getGlInterface()
        streamerContext.scope.launch {
            Log.i(TAG, "Clearing and reapplying ${streamerContext.appliedOverlays.size} overlays")

            glInterface.clearFilters()
            streamerContext.appliedOverlays.forEach { layer ->
                val filter = createOverlayFilter(
                    imageBytes = layer.imageBytes,
                    overlayType = layer.type,
                    position = translateOverlayPosition(layer.position),
                    overlayPosition = layer.position
                )
                glInterface.addFilter(filter)
                delay(16)
            }
        }
    }

    /**
     * Factory function to create the appropriate OpenGL filter for an overlay.
     *
     * @param imageBytes The raw image or GIF data.
     * @param overlayType The type of overlay (STATIC or GIF).
     * @param position The position mapped to Pedro library's [TranslateTo].
     * @param overlayPosition The high-level [OverlayPosition] used for aspect ratio calculations.
     */
    private fun createOverlayFilter(
        imageBytes: ByteArray,
        overlayType: OverlayType,
        position: TranslateTo,
        overlayPosition: OverlayPosition = OverlayPosition.CENTER
    ) = when (overlayType) {
        OverlayType.STATIC -> ImageObjectFilterRender().apply {
            val originalBitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            val rotatedBitmap = rotateBitmapIfNecessary(imageBytes, originalBitmap)

            val targetAspectRatio = streamerContext.videoWidth.toFloat() / streamerContext.videoHeight.toFloat()
            val finalBitmap = if (overlayPosition == OverlayPosition.FULL_SCREEN) {
                cropBitmapToAspectRatio(rotatedBitmap, targetAspectRatio)
            } else {
                fitBitmapToAspectRatio(rotatedBitmap, targetAspectRatio)
            }

            val scale = if (overlayPosition == OverlayPosition.FULL_SCREEN) 100f else 100f / 3f
            setScale(scale, scale)

            if (overlayPosition == OverlayPosition.FULL_SCREEN) {
                // Manually calculate center to bypass potential clamping issues in TranslateTo
                setPosition(50f - scale / 2f, 50f - scale / 2f)
            } else {
                setPosition(position)
            }
            setImage(finalBitmap)
        }

        OverlayType.GIF -> PaddedGifObjectFilterRender().apply {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, options)

            val width = options.outWidth
            val height = options.outHeight

            val targetAspectRatio = streamerContext.videoWidth.toFloat() / streamerContext.videoHeight.toFloat()
            val maxScale = if (overlayPosition == OverlayPosition.FULL_SCREEN) 100f else 100f / 3f
            val (scaleX, scaleY) = calculateScale(
                width,
                height,
                maxScale,
                targetAspectRatio = targetAspectRatio,
                isFill = (overlayPosition == OverlayPosition.FULL_SCREEN)
            )
            setScale(scaleX, scaleY)

            if (overlayPosition == OverlayPosition.FULL_SCREEN) {
                setPosition(50f - scaleX / 2f, 50f - scaleY / 2f)
            } else {
                setPosition(position)
            }

            setGif(ByteArrayInputStream(imageBytes))
        }
    }

    /**
     * Calculates the scale factors for an image to fit within the stream canvas while maintaining aspect ratio.
     *
     * @param imageWidth Width of the original image.
     * @param imageHeight Height of the original image.
     * @param maxScale The maximum allowed scale percentage (e.g., 100f for full screen).
     * @param targetAspectRatio The aspect ratio of the video stream.
     * @param isFill If true, the image will be scaled to cover the entire area (cropping if necessary).
     * @return A Pair containing the X and Y scale factors.
     */
    private fun calculateScale(
        imageWidth: Int,
        imageHeight: Int,
        maxScale: Float = 100f / 3f,
        targetAspectRatio: Float = 16f / 9f,
        isFill: Boolean = false
    ): Pair<Float, Float> {
        if (imageWidth <= 0 || imageHeight <= 0) return Pair(maxScale, maxScale)
        val imageAspectRatio = imageWidth.toFloat() / imageHeight.toFloat()

        return if (isFill) {
            if (imageAspectRatio > targetAspectRatio) {
                // Image is wider than screen, match height, scale width up (crop sides)
                Pair(maxScale * (imageAspectRatio / targetAspectRatio), maxScale)
            } else {
                // Image is narrower than screen, match width, scale height up (crop top/bottom)
                Pair(maxScale, maxScale * (targetAspectRatio / imageAspectRatio))
            }
        } else {
            if (imageAspectRatio > targetAspectRatio) {
                Pair(maxScale, maxScale * (targetAspectRatio / imageAspectRatio))
            } else {
                Pair(maxScale * (imageAspectRatio / targetAspectRatio), maxScale)
            }
        }
    }

    /**
     * Custom GifObjectFilterRender that ensures correct pixel alignment for certain GIF types.
     */
    private class PaddedGifObjectFilterRender : GifObjectFilterRender() {
        override fun drawFilter() {
            GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
            super.drawFilter()
        }
    }

    /**
     * Rotates the bitmap based on EXIF metadata to ensure it's displayed in the correct orientation.
     */
    private fun rotateBitmapIfNecessary(imageBytes: ByteArray, bitmap: Bitmap): Bitmap {
        val exifInterface = ExifInterface(ByteArrayInputStream(imageBytes))
        val orientation = exifInterface.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            else -> return bitmap
        }

        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /**
     * Crops a bitmap to match a target aspect ratio, centering the crop area.
     */
    private fun cropBitmapToAspectRatio(
        bitmap: Bitmap,
        targetAspectRatio: Float
    ): Bitmap {
        val sourceWidth = bitmap.width
        val sourceHeight = bitmap.height
        val sourceAspectRatio = sourceWidth.toFloat() / sourceHeight.toFloat()

        var cropWidth = sourceWidth
        var cropHeight = sourceHeight
        var cropX = 0
        var cropY = 0

        if (sourceAspectRatio > targetAspectRatio) {
            cropWidth = (sourceHeight * targetAspectRatio).roundToInt()
            cropX = (sourceWidth - cropWidth) / 2
        } else if (sourceAspectRatio < targetAspectRatio) {
            cropHeight = (sourceWidth / targetAspectRatio).roundToInt()
            cropY = (sourceHeight - cropHeight) / 2
        }
        val finalWidth = cropWidth.coerceAtMost(sourceWidth)
        val finalHeight = cropHeight.coerceAtMost(sourceHeight)
        val finalX = cropX.coerceAtMost(sourceWidth - finalWidth).coerceAtLeast(0)
        val finalY = cropY.coerceAtMost(sourceHeight - finalHeight).coerceAtLeast(0)

        return Bitmap.createBitmap(bitmap, finalX, finalY, finalWidth, finalHeight)
    }

    /**
     * Adds transparent padding to a bitmap to make it match a target aspect ratio.
     */
    fun fitBitmapToAspectRatio(
        bitmap: Bitmap,
        targetAspectRatio: Float,
        backgroundColor: Int = Color.TRANSPARENT
    ): Bitmap {
        val sourceWidth = bitmap.width
        val sourceHeight = bitmap.height
        val sourceAspectRatio = sourceWidth.toFloat() / sourceHeight.toFloat()

        var targetWidth = sourceWidth
        var targetHeight = sourceHeight
        var offsetX = 0
        var offsetY = 0

        if (sourceAspectRatio > targetAspectRatio) {
            // Image is wider than the target aspect ratio.
            // increase the height (add padding to top and bottom).
            targetWidth = sourceWidth
            targetHeight = (sourceWidth / targetAspectRatio).roundToInt()
            offsetY = (targetHeight - sourceHeight) / 2
        } else if (sourceAspectRatio < targetAspectRatio) {
            targetHeight = sourceHeight
            targetWidth = (sourceHeight * targetAspectRatio).roundToInt()
            offsetX = (targetWidth - sourceWidth) / 2
        }

        val config = bitmap.config ?: Bitmap.Config.ARGB_8888
        val resultBitmap = createBitmap(targetWidth, targetHeight, config)
        val canvas = Canvas(resultBitmap)

        canvas.drawColor(backgroundColor)
        canvas.drawBitmap(bitmap, offsetX.toFloat(), offsetY.toFloat(), null)

        return resultBitmap
    }

    /**
     * Maps the internal [OverlayPosition] to the Pedro library's [TranslateTo] enum.
     */
    private fun translateOverlayPosition(overlayPosition: OverlayPosition): TranslateTo {
        return when (overlayPosition) {
            OverlayPosition.TOP_LEFT -> TranslateTo.TOP_LEFT
            OverlayPosition.TOP -> TranslateTo.TOP
            OverlayPosition.TOP_RIGHT -> TranslateTo.TOP_RIGHT
            OverlayPosition.LEFT -> TranslateTo.LEFT
            OverlayPosition.CENTER -> TranslateTo.CENTER
            OverlayPosition.RIGHT -> TranslateTo.RIGHT
            OverlayPosition.BOTTOM_LEFT -> TranslateTo.BOTTOM_LEFT
            OverlayPosition.BOTTOM -> TranslateTo.BOTTOM
            OverlayPosition.BOTTOM_RIGHT -> TranslateTo.BOTTOM_RIGHT
            OverlayPosition.FULL_SCREEN -> TranslateTo.CENTER
        }
    }
}