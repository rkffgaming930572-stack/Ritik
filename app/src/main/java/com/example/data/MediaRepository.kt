package com.example.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.model.AspectRatioOption
import com.example.model.CapturedMediaItem
import com.example.model.FilmLook
import com.example.model.MediaExifDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MediaRepository(private val context: Context) {

    companion object {
        const val ALBUM_FOLDER = "Aperture"
        val RELATIVE_DIR: String = "${Environment.DIRECTORY_DCIM}/$ALBUM_FOLDER"
    }

    suspend fun loadCapturedMedia(): List<CapturedMediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<CapturedMediaItem>()
        items.addAll(queryImages())
        items.addAll(queryVideos())
        items.sortedByDescending { it.dateAddedSec }
    }

    private fun queryImages(): List<CapturedMediaItem> {
        val result = mutableListOf<CapturedMediaItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
        )
        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        } else {
            "${MediaStore.Images.Media.DATA} LIKE ?"
        }
        val selectionArgs = arrayOf("%DCIM/$ALBUM_FOLDER%")

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Images.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    result.add(
                        CapturedMediaItem(
                            id = id,
                            uri = uri,
                            displayName = cursor.getString(nameCol) ?: "Photo",
                            mimeType = cursor.getString(mimeCol) ?: "image/jpeg",
                            isVideo = false,
                            dateAddedSec = cursor.getLong(dateCol),
                            sizeBytes = cursor.getLong(sizeCol),
                            width = cursor.getInt(widthCol),
                            height = cursor.getInt(heightCol),
                        )
                    )
                }
            }
        }
        return result
    }

    private fun queryVideos(): List<CapturedMediaItem> {
        val result = mutableListOf<CapturedMediaItem>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DURATION,
        )
        val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
        } else {
            "${MediaStore.Video.Media.DATA} LIKE ?"
        }
        val selectionArgs = arrayOf("%DCIM/$ALBUM_FOLDER%")

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(collection, id)
                    result.add(
                        CapturedMediaItem(
                            id = id,
                            uri = uri,
                            displayName = cursor.getString(nameCol) ?: "Video",
                            mimeType = cursor.getString(mimeCol) ?: "video/mp4",
                            isVideo = true,
                            dateAddedSec = cursor.getLong(dateCol),
                            sizeBytes = cursor.getLong(sizeCol),
                            width = cursor.getInt(widthCol),
                            height = cursor.getInt(heightCol),
                            durationMs = cursor.getLong(durationCol),
                        )
                    )
                }
            }
        }
        return result
    }

    suspend fun saveProcessedPhoto(
        jpegBytes: ByteArray,
        rotationDegrees: Int,
        mirrorHorizontal: Boolean,
        aspectRatio: AspectRatioOption,
        filmLook: FilmLook,
        colorAdjustments: com.example.model.ColorAdjustments = com.example.model.ColorAdjustments.DEFAULT,
    ): Uri? = withContext(Dispatchers.IO) {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val filename = "IMG_$timestamp.jpg"
        val combinedMatrix = com.example.model.buildCombinedColorMatrix(filmLook, colorAdjustments)

        val exifRotation = readExifRotation(jpegBytes)
        val needsPixelTransform = mirrorHorizontal ||
            aspectRatio == AspectRatioOption.RATIO_1_1 ||
            combinedMatrix != null ||
            (rotationDegrees != 0 && exifRotation == 0)

        val outputBytes = if (!needsPixelTransform) {
            jpegBytes
        } else {
            val totalRotation = if (exifRotation != 0) exifRotation else rotationDegrees
            val decoded = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                ?: return@withContext null

            val matrix = Matrix().apply {
                if (totalRotation != 0) postRotate(totalRotation.toFloat())
                if (mirrorHorizontal) postScale(-1f, 1f)
            }
            val oriented = if (totalRotation != 0 || mirrorHorizontal) {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                    .also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            val cropped = if (aspectRatio == AspectRatioOption.RATIO_1_1) {
                val edge = minOf(oriented.width, oriented.height)
                val x = (oriented.width - edge) / 2
                val y = (oriented.height - edge) / 2
                Bitmap.createBitmap(oriented, x, y, edge, edge)
                    .also { if (it !== oriented) oriented.recycle() }
            } else {
                oriented
            }

            val finalBitmap = if (combinedMatrix != null) {
                val filtered = Bitmap.createBitmap(
                    cropped.width,
                    cropped.height,
                    Bitmap.Config.ARGB_8888,
                )
                val canvas = Canvas(filtered)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(ColorMatrix(combinedMatrix))
                }
                canvas.drawBitmap(cropped, 0f, 0f, paint)
                cropped.recycle()
                filtered
            } else {
                cropped
            }

            val stream = java.io.ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 98, stream)
            finalBitmap.recycle()
            stream.toByteArray()
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, RELATIVE_DIR)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val uri = context.contentResolver.insert(collection, values) ?: return@withContext null
        return@withContext try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(outputBytes)
            } ?: return@withContext null

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val finalizeValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(uri, finalizeValues, null, null)
            }
            uri
        } catch (_: Exception) {
            runCatching { context.contentResolver.delete(uri, null, null) }
            null
        }
    }

    private fun readExifRotation(bytes: ByteArray): Int = runCatching {
        ByteArrayInputStream(bytes).use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }
    }.getOrDefault(0)

    suspend fun deleteMedia(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    suspend fun buildPickedMediaItem(uri: Uri): CapturedMediaItem = withContext(Dispatchers.IO) {
        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val isVideo = mime.startsWith("video/")
        var displayName = if (isVideo) "Picked Video" else "Picked Photo"
        var sizeBytes = 0L

        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        CapturedMediaItem(
            id = uri.hashCode().toLong(),
            uri = uri,
            displayName = displayName,
            mimeType = mime,
            isVideo = isVideo,
            dateAddedSec = System.currentTimeMillis() / 1000L,
            sizeBytes = sizeBytes,
            width = 0,
            height = 0,
        )
    }

    suspend fun loadExifDetails(item: CapturedMediaItem): MediaExifDetails? =
        withContext(Dispatchers.IO) {
            if (item.isVideo) return@withContext null
            runCatching {
                context.contentResolver.openInputStream(item.uri)?.use { input ->
                    val exif = ExifInterface(input)
                    val make = exif.getAttribute(ExifInterface.TAG_MAKE)
                    val model = exif.getAttribute(ExifInterface.TAG_MODEL)
                    val cameraName = listOfNotNull(make, model)
                        .joinToString(" ")
                        .trim()
                        .ifEmpty { null }
                    val aperture = exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { "f/$it" }
                    val exposure = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)?.let { raw ->
                        raw.toDoubleOrNull()?.let { seconds ->
                            if (seconds in 0.0..0.5 && seconds > 0.0) {
                                "1/${Math.round(1.0 / seconds)}s"
                            } else {
                                "${String.format(Locale.US, "%.2f", seconds)}s"
                            }
                        } ?: raw
                    }
                    @Suppress("DEPRECATION")
                    val iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS)
                        ?.let { "ISO $it" }
                    val focal = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH)?.let { raw ->
                        if (raw.contains("/")) {
                            val parts = raw.split("/")
                            val num = parts.getOrNull(0)?.toDoubleOrNull()
                            val den = parts.getOrNull(1)?.toDoubleOrNull()
                            if (num != null && den != null && den != 0.0) {
                                "${String.format(Locale.US, "%.1f", num / den)} mm"
                            } else {
                                null
                            }
                        } else {
                            "$raw mm"
                        }
                    }
                    MediaExifDetails(
                        cameraModel = cameraName,
                        aperture = aperture,
                        exposureTime = exposure,
                        iso = iso,
                        focalLength = focal,
                    )
                }
            }.getOrNull()
        }
}
