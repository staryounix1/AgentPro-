package com.example

import com.example.data.model.ChecklistStep
import com.example.data.model.ContentProject
import com.example.data.model.ProjectStatus
import com.example.data.settings.AiProvider
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentProjectTest {

    @Test
    fun checklistBitmask_togglesAndCountsCorrectly() {
        var project = ContentProject(title = "Test Reel", checklistMask = 0L)
        assertEquals(0, project.completedStepsCount())
        assertFalse(project.isStepDone(ChecklistStep.HOOK_PICKED))

        project = project.copy(checklistMask = project.toggleStepMask(ChecklistStep.HOOK_PICKED))
        assertTrue(project.isStepDone(ChecklistStep.HOOK_PICKED))
        assertEquals(1, project.completedStepsCount())

        project = project.copy(checklistMask = project.toggleStepMask(ChecklistStep.CLIPS_TRIMMED))
        assertTrue(project.isStepDone(ChecklistStep.CLIPS_TRIMMED))
        assertEquals(2, project.completedStepsCount())

        project = project.copy(checklistMask = project.toggleStepMask(ChecklistStep.HOOK_PICKED))
        assertFalse(project.isStepDone(ChecklistStep.HOOK_PICKED))
        assertEquals(1, project.completedStepsCount())
    }

    @Test
    fun projectStatus_fallsBackSafelyOnUnknownRawValue() {
        assertEquals(ProjectStatus.READY, ProjectStatus.fromRaw("READY"))
        assertEquals(ProjectStatus.SCRIPTED, ProjectStatus.fromRaw("LEGACY_OR_UNKNOWN"))
        assertEquals(ProjectStatus.SCRIPTED, ProjectStatus.fromRaw(null))
    }

    @Test
    fun projectDefaults_matchFirestoreSchemaInvariants() {
        val project = ContentProject(title = "Quick Montage")
        assertEquals("", project.id)
        assertEquals(0L, project.checklistMask)
        assertTrue(project.hooks.isEmpty())
        assertTrue(project.shotList.isEmpty())
        assertTrue(project.hashtags.isEmpty())
    }

    @Test
    fun aiWorkflowSteps_coverAllFiveStagesInOrder() {
        val steps = AiWorkflowStep.entries
        assertEquals(5, steps.size)
        assertEquals(listOf(1, 2, 3, 4, 5), steps.map { it.stepNumber })
        assertEquals(AiWorkflowStep.IDEA_GEN, steps.first())
        assertEquals(AiWorkflowStep.CAPTION_SEO, steps.last())
    }

    @Test
    fun stepProviderConfig_masksKeysAndSelectsDefaultModels() {
        assertEquals("gpt-4o-mini", AiProvider.OPENAI.defaultModelFor(AiWorkflowStep.IDEA_GEN))
        assertEquals("gpt-image-1", AiProvider.OPENAI.defaultModelFor(AiWorkflowStep.COVER_ART))

        val builtIn = StepProviderConfig(step = AiWorkflowStep.IDEA_GEN)
        assertFalse(builtIn.isCustomConfigured)
        assertEquals("No key set", builtIn.maskedKeyPreview())

        val shortKey = StepProviderConfig(
            step = AiWorkflowStep.SCRIPT_HOOKS,
            provider = AiProvider.OPENAI,
            apiKey = "sk-1234"
        )
        assertTrue(shortKey.isCustomConfigured)
        assertEquals("••••", shortKey.maskedKeyPreview())

        val longKey = StepProviderConfig(
            step = AiWorkflowStep.CAPTION_SEO,
            provider = AiProvider.GROQ,
            apiKey = "gsk_abcdefgh1234"
        )
        assertEquals("gsk_••••1234", longKey.maskedKeyPreview())
    }
}
