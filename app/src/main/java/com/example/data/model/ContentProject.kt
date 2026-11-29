package com.example.data.model

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.Keep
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

@Keep
@IgnoreExtraProperties
data class ContentProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val topic: String = "",
    val platform: String = "TikTok / Reels",
    val tone: String = "Viral",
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

    fun isStepDone(step: ChecklistStep): Boolean =
        (checklistMask and step.bitValue) != 0L

    fun completedStepsCount(): Int =
        ChecklistStep.entries.count { isStepDone(it) }

    fun toggleStepMask(step: ChecklistStep): Long =
        checklistMask xor step.bitValue
}

data class GeneratedContentPack(
    val title: String,
    val hooks: List<String>,
    val scriptText: String,
    val shotList: List<String>,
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
