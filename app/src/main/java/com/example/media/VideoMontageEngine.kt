package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.model.VideoClipSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class VideoMontageEngine(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null

    suspend fun inspectClip(uri: Uri): VideoClipSegment = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri)
        val retriever = MediaMetadataRetriever()
        var durationMs = 5_000L
        var thumb: Bitmap? = null
        try {
            retriever.setDataSource(context, uri)
            val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            durationMs = durationStr?.toLongOrNull()?.coerceAtLeast(500L) ?: 5_000L
            thumb = retriever.getFrameAtTime(
                (durationMs * 1000L) / 4L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )
        } catch (_: Exception) {
            // Keep safe defaults if metadata probe fails
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        VideoClipSegment(
            id = UUID.randomUUID().toString(),
            uri = uri,
            displayName = displayName,
            durationMs = durationMs,
            startMs = 0L,
            endMs = durationMs,
            speed = 1.0f,
            muteAudio = false,
            thumbnail = thumb
        )
    }

    private fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Clip"
    }

    fun startExport(
        clips: List<VideoClipSegment>,
        targetHeight: Int,
        voiceoverFile: File? = null,
        muteClipsWhenVoiceover: Boolean = false,
        onProgress: (Int) -> Unit,
        onCompleted: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        cancelExport()
        if (clips.isEmpty()) {
            onError("Pick at least one video clip to export.")
            return
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outputFile = File(exportDir, "ClipAgent_${System.currentTimeMillis()}.mp4")

        val hasValidVoiceover = voiceoverFile != null && voiceoverFile.exists() && voiceoverFile.length() > 128L

        val editedItems = clips.map { clip ->
            val mediaItem = MediaItem.Builder()
                .setUri(clip.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.startMs)
                        .setEndPositionMs(clip.endMs.coerceAtLeast(clip.startMs + 250L))
                        .build()
                )
                .build()

            val videoEffects = buildList<Effect> {
                if (targetHeight > 0) {
                    add(Presentation.createForHeight(targetHeight))
                }
            }
            val shouldMuteClip = clip.muteAudio || (hasValidVoiceover && muteClipsWhenVoiceover)
            val audioProcessors = buildList {
                if (clip.speed != 1.0f && !shouldMuteClip) {
                    val sonic = SonicAudioProcessor().apply {
                        setSpeed(clip.speed)
                    }
                    add(sonic)
                }
            }

            EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(shouldMuteClip)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val videoSequence = EditedMediaItemSequence.Builder(editedItems).build()
        val composition = if (hasValidVoiceover) {
            val voMediaItem = MediaItem.fromUri(Uri.fromFile(voiceoverFile!!))
            val voEditedItem = EditedMediaItem.Builder(voMediaItem).build()
            val audioSequence = EditedMediaItemSequence.Builder(listOf(voEditedItem)).build()
            Composition.Builder(listOf(videoSequence, audioSequence)).build()
        } else {
            Composition.Builder(videoSequence).build()
        }

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopProgressPolling()
                    activeTransformer = null
                    onProgress(100)
                    onCompleted(outputFile)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    stopProgressPolling()
                    activeTransformer = null
                    onError(exportException.localizedMessage ?: "Export failed (${exportException.errorCodeName})")
                }
            })
            .build()

        activeTransformer = transformer
        transformer.start(composition, outputFile.absolutePath)

        val progressHolder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val t = activeTransformer ?: return
                val state = t.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(progressHolder.progress)
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 350L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 350L)
    }

    fun cancelExport() {
        stopProgressPolling()
        activeTransformer?.cancel()
        activeTransformer = null
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    suspend fun saveVideoToGallery(sourceFile: File): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val fileName = sourceFile.name
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ClipAgent")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create MediaStore video entry")

            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: throw IllegalStateException("Unable to open output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveImageToGallery(bitmap: Bitmap, title: String): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val safeName = title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "cover" }
            val fileName = "ClipAgent_${safeName}_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ClipAgent")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create MediaStore image entry")

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)
            } ?: throw IllegalStateException("Unable to open image output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
