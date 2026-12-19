package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.example.data.model.BoothConstants
import com.example.data.model.MediaPost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class ValidatedMediaSelection(
    val sourceUri: Uri,
    val mediaType: String,
    val mimeType: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val videoAspectRatio: Double?,
    val autoVideoThumbnailData: String?
)

object MediaValidationHelper {

    private val allowedAudioMimes = setOf("audio/mpeg", "audio/mp3", "audio/wav", "audio/x-wav", "audio/wave")
    private val allowedVideoMimes = setOf("video/mp4")

    suspend fun validatePickedMedia(
        context: Context,
        uri: Uri,
        expectedType: String
    ): Result<ValidatedMediaSelection> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val rawMime = resolver.getType(uri)?.lowercase()

            var displayName = "booth_upload"
            var fileSize = -1L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) fileSize = cursor.getLong(sizeIdx)
                    }
                }

            val lowerName = displayName.lowercase()
            val resolvedMime = when {
                expectedType == MediaPost.MEDIA_TYPE_AUDIO && (rawMime in allowedAudioMimes || lowerName.endsWith(".mp3") || lowerName.endsWith(".wav")) -> {
                    if (lowerName.endsWith(".wav") || rawMime?.contains("wav") == true) "audio/wav" else "audio/mpeg"
                }
                expectedType == MediaPost.MEDIA_TYPE_VIDEO && (rawMime in allowedVideoMimes || lowerName.endsWith(".mp4")) -> {
                    "video/mp4"
                }
                else -> {
                    val expectedLabel = if (expectedType == MediaPost.MEDIA_TYPE_AUDIO) "MP3 or WAV audio" else "MP4 video"
                    return@withContext Result.failure(IllegalArgumentException("Unsupported file format. Please select a valid $expectedLabel file."))
                }
            }

            if (fileSize <= 0L) {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) fileSize = afd.length
                }
            }
            if (fileSize <= 0L) {
                resolver.openInputStream(uri)?.use { stream ->
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        total += read
                    }
                    fileSize = total
                }
            }

            if (fileSize <= 0L) {
                return@withContext Result.failure(IllegalArgumentException("Selected file is empty or unreadable."))
            }
            if (fileSize > MediaPost.MAX_FILE_SIZE_BYTES) {
                val mb = fileSize / (1024.0 * 1024.0)
                return@withContext Result.failure(
                    IllegalArgumentException("File is %.1f MB, exceeding the 50 MB upload limit.".format(mb))
                )
            }

            val retriever = MediaMetadataRetriever()
            val durationMs: Long
            var videoAspectRatio: Double? = null
            var autoThumb: String? = null
            try {
                retriever.setDataSource(context, uri)
                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                durationMs = durationStr?.toLongOrNull() ?: 0L
                if (expectedType == MediaPost.MEDIA_TYPE_VIDEO) {
                    val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toDoubleOrNull()
                    val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toDoubleOrNull()
                    val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                    if (rawW != null && rawH != null && rawW > 0.0 && rawH > 0.0) {
                        val isRotated = rotation == 90 || rotation == 270
                        val orientedW = if (isRotated) rawH else rawW
                        val orientedH = if (isRotated) rawW else rawH
                        videoAspectRatio = (orientedW / orientedH).coerceIn(0.45, 2.4)
                    }
                    val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime(0L)
                    if (frame != null) {
                        if (videoAspectRatio == null && frame.width > 0 && frame.height > 0) {
                            videoAspectRatio = (frame.width.toDouble() / frame.height.toDouble()).coerceIn(0.45, 2.4)
                        }
                        autoThumb = encodeBitmapToDataUri(frame, maxDimension = 480, quality = 70)
                        frame.recycle()
                    }
                }
            } finally {
                runCatching { retriever.release() }
            }

            if (durationMs <= 0L) {
                return@withContext Result.failure(IllegalArgumentException("Could not read media duration. Please choose another file."))
            }
            if (durationMs > MediaPost.MAX_DURATION_MS) {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        "Duration is ${BoothConstants.formatDuration(durationMs)}. BOOTH uploads are capped at 3:00 max."
                    )
                )
            }

            Result.success(
                ValidatedMediaSelection(
                    sourceUri = uri,
                    mediaType = expectedType,
                    mimeType = resolvedMime,
                    fileName = displayName,
                    fileSizeBytes = fileSize,
                    durationMs = durationMs,
                    videoAspectRatio = videoAspectRatio,
                    autoVideoThumbnailData = autoThumb
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException(e.localizedMessage ?: "Failed to inspect selected media file."))
        }
    }

    suspend fun copyMediaToPersistentStorage(
        context: Context,
        sourceUri: Uri,
        postId: String,
        mimeType: String,
        totalBytes: Long,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val mediaDir = File(context.filesDir, "booth_media")
            if (!mediaDir.exists()) mediaDir.mkdirs()
            val ext = when (mimeType) {
                "audio/wav", "audio/x-wav" -> "wav"
                "video/mp4" -> "mp4"
                else -> "mp3"
            }
            val destFile = File(mediaDir, "$postId.$ext")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var copied = 0L
                    val safeTotal = totalBytes.coerceAtLeast(1L)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        onProgress((copied.toFloat() / safeTotal.toFloat()).coerceIn(0.05f, 0.9f))
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read media stream"))

            onProgress(0.92f)
            Result.success(Uri.fromFile(destFile).toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun compressImageUriToDataUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 360
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val original = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext Result.failure(IllegalArgumentException("Could not decode selected image"))

            val encoded = encodeBitmapToDataUri(original, maxDimension = maxDimension, quality = 74)
            original.recycle()
            if (encoded.length > 175_000) {
                return@withContext Result.failure(IllegalArgumentException("Image could not be compressed under limit"))
            }
            Result.success(encoded)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun encodeBitmapToDataUri(
        bitmap: Bitmap,
        maxDimension: Int,
        quality: Int
    ): String {
        val ratio = minOf(
            maxDimension.toFloat() / bitmap.width.toFloat(),
            maxDimension.toFloat() / bitmap.height.toFloat(),
            1.0f
        )
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (targetW != bitmap.width || targetH != bitmap.height) {
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else bitmap

        val baos = ByteArrayOutputStream()
        var currentQuality = quality
        do {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, currentQuality, baos)
            currentQuality -= 10
        } while (baos.size() > 110_000 && currentQuality >= 35)

        if (scaled !== bitmap) scaled.recycle()
        val base64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$base64"
    }
}
