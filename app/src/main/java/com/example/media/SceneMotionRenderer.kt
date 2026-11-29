package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.example.data.ai.CoverAspect
import com.example.data.model.CameraMotionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Renders an AI-generated scene Bitmap into a smooth 24fps H.264 MP4 motion clip
 * using hardware Surface Canvas + MediaCodec + MediaMuxer according to the scene's motion prompt.
 */
class SceneMotionRenderer(private val context: Context) {

    suspend fun renderAnimatedClip(
        bitmap: Bitmap,
        motionType: CameraMotionType,
        aspect: CoverAspect = CoverAspect.VERTICAL_9_16,
        durationMs: Long = 4_000L,
        sceneNumber: Int = 1
    ): File = withContext(Dispatchers.IO) {
        val (outWidth, outHeight) = when (aspect) {
            CoverAspect.VERTICAL_9_16 -> 720 to 1280
            CoverAspect.LANDSCAPE_16_9 -> 1280 to 720
            CoverAspect.SQUARE_1_1 -> 720 to 720
        }
        val fps = 24
        val frameDurationUs = 1_000_000L / fps
        val totalFrames = ((durationMs.coerceIn(1_500L, 12_000L) * fps) / 1000L).toInt().coerceAtLeast(24)

        val clipDir = File(context.cacheDir, "scene_clips").apply { mkdirs() }
        val outputFile = File(clipDir, "scene_${sceneNumber}_${System.currentTimeMillis()}.mp4")

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outWidth, outHeight).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var muxer: MediaMuxer? = null
        var inputSurface: android.view.Surface? = null
        var muxerStarted = false
        var trackIndex = -1
        var emittedFrames = 0L

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        val matrix = Matrix()

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) {
                encoder.signalEndOfInputStream()
            }
            val bufferInfo = MediaCodec.BufferInfo()
            while (true) {
                val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 0L)
                when {
                    outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) break
                    }
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (muxerStarted) error("MediaCodec format changed twice")
                        val m = muxer ?: error("Muxer null")
                        trackIndex = m.addTrack(encoder.outputFormat)
                        m.start()
                        muxerStarted = true
                    }
                    outputIndex >= 0 -> {
                        val encodedData = encoder.getOutputBuffer(outputIndex)
                            ?: error("Encoder output buffer was null")
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size != 0 && muxerStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            bufferInfo.presentationTimeUs = emittedFrames * frameDurationUs
                            emittedFrames++
                            muxer?.writeSampleData(trackIndex, encodedData, bufferInfo)
                        }
                        val eosReached = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                        encoder.releaseOutputBuffer(outputIndex, false)
                        if (eosReached) break
                    }
                }
            }
        }

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val srcW = bitmap.width.toFloat().coerceAtLeast(1f)
            val srcH = bitmap.height.toFloat().coerceAtLeast(1f)
            val baseScale = max(outWidth / srcW, outHeight / srcH)

            for (frameIdx in 0 until totalFrames) {
                val rawT = frameIdx.toFloat() / (totalFrames - 1).coerceAtLeast(1)
                // Smooth ease-in-out cubic curve
                val t = if (rawT < 0.5f) 4f * rawT * rawT * rawT else 1f - (-2f * rawT + 2f).let { it * it * it } / 2f

                val (zoomFactor, panFracX, panFracY) = when (motionType) {
                    CameraMotionType.ZOOM_IN -> Triple(1.0f + 0.16f * t, 0f, 0f)
                    CameraMotionType.ZOOM_OUT -> Triple(1.16f - 0.16f * t, 0f, 0f)
                    CameraMotionType.PAN_LEFT -> Triple(1.14f, 0.05f - 0.10f * t, 0f)
                    CameraMotionType.PAN_RIGHT -> Triple(1.14f, -0.05f + 0.10f * t, 0f)
                    CameraMotionType.DRIFT_UP -> Triple(1.14f, 0f, 0.05f - 0.10f * t)
                    CameraMotionType.PULSE_DRAMATIC -> {
                        val pulse = 1.08f + 0.08f * t + 0.015f * sin(rawT * 4f * PI).toFloat()
                        val swayX = 0.015f * cos(rawT * 3f * PI).toFloat()
                        Triple(pulse, swayX, 0f)
                    }
                }

                val scale = baseScale * zoomFactor
                val scaledW = srcW * scale
                val scaledH = srcH * scale
                val tx = (outWidth - scaledW) / 2f + (panFracX * outWidth)
                val ty = (outHeight - scaledH) / 2f + (panFracY * outHeight)

                matrix.reset()
                matrix.postScale(scale, scale)
                matrix.postTranslate(tx, ty)

                val canvas = inputSurface.lockHardwareCanvas()
                try {
                    canvas.drawColor(Color.BLACK)
                    canvas.drawBitmap(bitmap, matrix, paint)
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)
            }

            drainEncoder(endOfStream = true)
            outputFile
        } finally {
            try {
                inputSurface?.release()
            } catch (_: Exception) {
            }
            try {
                encoder.stop()
            } catch (_: Exception) {
            }
            try {
                encoder.release()
            } catch (_: Exception) {
            }
            try {
                if (muxerStarted) muxer?.stop()
            } catch (_: Exception) {
            }
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
        }
    }
}
