package com.example.data.model

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.Keep
import com.example.data.settings.ContentCategory
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProjectStatus(val label: String) {
    IDEA("Idea"),
    SCRIPTED("Scripted"),
    FILMED("Filmed"),
    EDITED("Edited"),
    READY("Ready");

    companion object {
        fun fromRaw(raw: String?): ProjectStatus =
            entries.firstOrNull { it.name == raw } ?: SCRIPTED
    }
}

enum class ChecklistStep(val bitIndex: Int, val label: String) {
    HOOK_PICKED(0, "Hook selected"),
    SCRIPT_FILMED(1, "Script filmed via Teleprompter"),
    CLIPS_TRIMMED(2, "Montage clips cut & trimmed"),
    COVER_CREATED(3, "Cover / Thumbnail generated"),
    CAPTION_COPIED(4, "Caption & hashtags ready");

    val bitValue: Long get() = 1L shl bitIndex
}

enum class CameraMotionType(val label: String) {
    ZOOM_IN("Slow Dolly Zoom-In"),
    ZOOM_OUT("Dramatic Pull-Back Reveal"),
    PAN_LEFT("Smooth Pan Left"),
    PAN_RIGHT("Dynamic Pan Right"),
    DRIFT_UP("Tilt-Up Rise"),
    PULSE_DRAMATIC("Handheld Tension Push");

    companion object {
        fun fromRaw(raw: String?): CameraMotionType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ZOOM_IN

        fun fromMotionPrompt(prompt: String): CameraMotionType {
            val lower = prompt.lowercase()
            return when {
                lower.contains("pull back") || lower.contains("zoom out") || lower.contains("dolly out") -> ZOOM_OUT
                lower.contains("pan left") || lower.contains("tracking left") -> PAN_LEFT
                lower.contains("pan right") || lower.contains("tracking right") || lower.contains("whip pan") -> PAN_RIGHT
                lower.contains("tilt up") || lower.contains("crane up") || lower.contains("rise") -> DRIFT_UP
                lower.contains("handheld") || lower.contains("shake") || lower.contains("dramatic") || lower.contains("crash") -> PULSE_DRAMATIC
                else -> ZOOM_IN
            }
        }
    }
}

data class ProductionScene(
    val sceneNumber: Int,
    val timing: String,
    val cameraMove: CameraMotionType,
    val spokenLine: String,
    val imagePrompt: String,
    val motionPrompt: String
) {
    fun encodeToShotLine(): String {
        fun clean(s: String): String = s.replace("\n", " ").replace("|||", "/").trim()
        return listOf(
            "SCENE",
            sceneNumber.toString(),
            clean(timing),
            cameraMove.name,
            clean(spokenLine),
            clean(imagePrompt),
            clean(motionPrompt)
        ).joinToString(" ||| ")
    }

    fun toDisplaySummary(): String =
        "$timing | ${cameraMove.label} | ${spokenLine.ifBlank { imagePrompt }}"

    companion object {
        fun decodeFromShotLine(raw: String, fallbackIndex: Int): ProductionScene {
            val parts = raw.split(" ||| ")
            return if (parts.size >= 7 && parts[0] == "SCENE") {
                ProductionScene(
                    sceneNumber = parts[1].toIntOrNull() ?: (fallbackIndex + 1),
                    timing = parts[2].ifBlank { "00:0${fallbackIndex * 4}-00:0${(fallbackIndex + 1) * 4}" },
                    cameraMove = CameraMotionType.fromRaw(parts[3]),
                    spokenLine = parts[4],
                    imagePrompt = parts[5],
                    motionPrompt = parts[6]
                )
            } else {
                val cleanRaw = raw.trim()
                ProductionScene(
                    sceneNumber = fallbackIndex + 1,
                    timing = "Scene ${fallbackIndex + 1}",
                    cameraMove = CameraMotionType.fromMotionPrompt(cleanRaw),
                    spokenLine = cleanRaw,
                    imagePrompt = cleanRaw,
                    motionPrompt = "Slow cinematic push-in camera movement with natural atmospheric depth on: $cleanRaw"
                )
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ContentProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val topic: String = "",
    val platform: String = "TikTok / Reels",
    val tone: String = ContentCategory.STORY.name,
    val targetDuration: String = "60s",
    val language: String = "Darija / Arabic",
    val status: String = ProjectStatus.SCRIPTED.name,
    val hooks: List<String> = emptyList(),
    val selectedHook: String = "",
    val scriptText: String = "",
    val shotList: List<String> = emptyList(),
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val coverPrompt: String = "",
    val editingNotes: String = "",
    val checklistMask: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: ProjectStatus
        get() = ProjectStatus.fromRaw(status)

    val parsedCategory: ContentCategory
        get() = ContentCategory.fromRaw(tone)

    val parsedScenes: List<ProductionScene>
        get() = shotList.mapIndexed { idx, line ->
            ProductionScene.decodeFromShotLine(line, idx)
        }

    fun isStepDone(step: ChecklistStep): Boolean =
        (checklistMask and step.bitValue) != 0L

    fun completedStepsCount(): Int =
        ChecklistStep.entries.count { isStepDone(it) }

    fun toggleStepMask(step: ChecklistStep): Long =
        checklistMask xor step.bitValue
}

data class GeneratedContentPack(
    val title: String,
    val category: ContentCategory = ContentCategory.STORY,
    val hooks: List<String>,
    val scriptText: String,
    val shotList: List<String>,
    val scenes: List<ProductionScene> = emptyList(),
    val caption: String,
    val hashtags: List<String>,
    val coverPrompt: String,
    val editingNotes: String
)

data class VideoClipSegment(
    val id: String,
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val startMs: Long = 0L,
    val endMs: Long = durationMs,
    val speed: Float = 1.0f,
    val muteAudio: Boolean = false,
    val thumbnail: Bitmap? = null
) {
    val trimmedDurationMs: Long
        get() = ((endMs - startMs).coerceAtLeast(0L) / speed).toLong()
}
