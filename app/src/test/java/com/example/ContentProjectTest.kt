package com.example

import com.example.auth.isFirebaseConfigurationError
import com.example.data.ai.CategoryMegaPrompts
import com.example.data.model.CameraMotionType
import com.example.data.model.ChecklistStep
import com.example.data.model.ContentProject
import com.example.data.model.ProductionScene
import com.example.data.model.ProjectStatus
import com.example.data.settings.AiProvider
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.ContentCategory
import com.example.data.settings.ContentIdea
import com.example.data.settings.StepProviderConfig
import com.example.data.settings.detectProviderFromApiKey
import com.example.data.settings.freeProviderSuggestionsFor
import com.example.data.settings.pickPreferredModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun detectProviderFromApiKey_matchesPrefixesAndRejectsInvalidInputs() {
        assertEquals(AiProvider.ANTHROPIC, detectProviderFromApiKey("sk-ant-api03-1234567890abcdef"))
        assertEquals(AiProvider.OPENROUTER, detectProviderFromApiKey("sk-or-v1-1234567890abcdef"))
        assertEquals(AiProvider.GROQ, detectProviderFromApiKey("gsk_1234567890abcdefghij"))
        assertEquals(AiProvider.GEMINI_API, detectProviderFromApiKey("AIzaSyDummyTestKey1234567890"))
        assertEquals(AiProvider.HUGGINGFACE, detectProviderFromApiKey("hf_1234567890abcdefghijkl"))
        assertEquals(AiProvider.TOGETHER, detectProviderFromApiKey("tgp_v1_1234567890abcdefghij"))
        assertEquals(AiProvider.OPENAI, detectProviderFromApiKey("sk-proj-1234567890abcdefghij"))

        assertNull(detectProviderFromApiKey("sk-short"))
        assertNull(detectProviderFromApiKey("sk-proj-has space 1234567890"))
        assertNull(detectProviderFromApiKey("unknown_key_123456789012345"))
    }

    @Test
    fun pickPreferredModel_respectsStepType() {
        val openAiModels = listOf("gpt-4o", "gpt-4o-mini", "dall-e-3")
        assertEquals("gpt-4o-mini", pickPreferredModel(openAiModels, AiProvider.OPENAI, AiWorkflowStep.IDEA_GEN))
        assertEquals("dall-e-3", pickPreferredModel(listOf("gpt-4o", "dall-e-3"), AiProvider.OPENAI, AiWorkflowStep.COVER_ART))

        val geminiModels = listOf("gemini-2.0-flash", "imagen-3.0-generate-001")
        assertEquals("gemini-2.0-flash", pickPreferredModel(geminiModels, AiProvider.GEMINI_API, AiWorkflowStep.SCRIPT_HOOKS))
        assertEquals("imagen-3.0-generate-001", pickPreferredModel(geminiModels, AiProvider.GEMINI_API, AiWorkflowStep.COVER_ART))
    }

    @Test
    fun freeProviderSuggestions_providesFourCompatibleOptionsWithHttpsLinksPerStep() {
        AiWorkflowStep.entries.forEach { step ->
            val suggestions = freeProviderSuggestionsFor(step)
            assertEquals(4, suggestions.size)
            suggestions.forEach { suggestion ->
                assertTrue(suggestion.websiteUrl.startsWith("https://"))
                assertTrue(suggestion.recommendedModel.isNotBlank())
                if (step == AiWorkflowStep.COVER_ART) {
                    assertTrue(suggestion.provider.supportsImage)
                } else {
                    assertTrue(suggestion.provider.supportsText)
                }
            }
        }
        assertTrue(AiProvider.GEMINI_API.supportsText && AiProvider.GEMINI_API.supportsImage)
    }

    @Test
    fun firebaseConfigError_detectsCommonMessages() {
        assertTrue(isFirebaseConfigurationError("API key not valid. Please pass a valid API key."))
        assertTrue(isFirebaseConfigurationError("Default FirebaseApp is not initialized"))
        assertFalse(isFirebaseConfigurationError("Invalid email or password."))
        assertFalse(isFirebaseConfigurationError(null))
    }

    @Test
    fun contentCategory_resolvesAllFourGenresAndArabicLabels() {
        assertEquals(4, ContentCategory.entries.size)
        assertEquals("قصة", ContentCategory.STORY.arabicLabel)
        assertEquals("معلومات", ContentCategory.FACTS.arabicLabel)
        assertEquals("مسلسل", ContentCategory.SERIES.arabicLabel)
        assertEquals("كرتون", ContentCategory.CARTOON.arabicLabel)

        assertEquals(ContentCategory.SERIES, ContentCategory.fromRaw("مسلسل"))
        assertEquals(ContentCategory.CARTOON, ContentCategory.fromRaw("cartoon"))
        assertEquals(ContentCategory.FACTS, ContentCategory.fromRaw("FACTS"))
        assertEquals(ContentCategory.STORY, ContentCategory.fromRaw("unknown"))
    }

    @Test
    fun categoryMegaPrompts_enforceSocialPlatformsAndSixLayerMotionSpec() {
        val searchPrompt = CategoryMegaPrompts.buildSocialViralSearchPrompt(
            keywordOrIdea = "AI Tools",
            audience = "Creators",
            language = "Darija / Arabic"
        )
        assertTrue(searchPrompt.contains("Facebook"))
        assertTrue(searchPrompt.contains("TikTok"))
        assertTrue(searchPrompt.contains("Instagram"))
        assertTrue(searchPrompt.contains("5"))

        ContentCategory.entries.forEach { category ->
            val mega = CategoryMegaPrompts.buildCategoryMegaPrompt(
                category = category,
                topic = "Test Story",
                platform = "TikTok",
                targetDuration = "45s",
                language = "Darija / Arabic"
            )
            assertTrue(mega.contains(category.arabicLabel))
            assertTrue(mega.contains("imagePrompt"))
            assertTrue(mega.contains("spokenLine"))
            assertTrue(mega.contains("motionPrompt"))
            assertTrue(mega.contains("6-LAYER IMAGE-TO-VIDEO MOTION PROMPT"))
        }
    }

    @Test
    fun productionScene_roundtripsLosslesslyAcrossFirestoreShotList() {
        val original = ProductionScene(
            sceneNumber = 2,
            timing = "00:04-00:08",
            cameraMove = CameraMotionType.PAN_RIGHT,
            spokenLine = "شوفو شنو وقع من بعد ما تحل الباب",
            imagePrompt = "35mm moody dark hallway, wooden door cracking open, golden rim light",
            motionPrompt = "Dynamic pan right following the opening door, floating dust particles in light beam"
        )
        val encoded = original.encodeToShotLine()
        val decoded = ProductionScene.decodeFromShotLine(encoded, 1)
        assertEquals(original, decoded)

        val legacy = ProductionScene.decodeFromShotLine("00:00-00:03 | Close-up hook shot", 0)
        assertEquals(1, legacy.sceneNumber)
        assertTrue(legacy.motionPrompt.isNotBlank())
    }

    @Test
    fun cameraMotionType_parsesDirectionKeywordsFromMotionPrompt() {
        assertEquals(CameraMotionType.ZOOM_OUT, CameraMotionType.fromMotionPrompt("Dramatic pull back reveal from face"))
        assertEquals(CameraMotionType.PAN_LEFT, CameraMotionType.fromMotionPrompt("Smooth pan left across neon street"))
        assertEquals(CameraMotionType.PAN_RIGHT, CameraMotionType.fromMotionPrompt("Fast whip pan right into action"))
        assertEquals(CameraMotionType.DRIFT_UP, CameraMotionType.fromMotionPrompt("Slow crane up / tilt up sky reveal"))
        assertEquals(CameraMotionType.PULSE_DRAMATIC, CameraMotionType.fromMotionPrompt("Tense handheld drift with micro breathing"))
        assertEquals(CameraMotionType.ZOOM_IN, CameraMotionType.fromMotionPrompt("Subtle dolly push-in on eyes"))

        val idea = ContentIdea(
            title = "Test",
            hookPreview = "Wait...",
            angle = "Story",
            whyItWorks = "Hook",
            estimatedDuration = "45s"
        )
        assertEquals("TikTok", idea.sourcePlatform)
    }
}
