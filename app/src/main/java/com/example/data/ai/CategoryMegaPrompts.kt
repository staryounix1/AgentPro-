package com.example.data.ai

import com.example.data.settings.ContentCategory

/**
 * State-of-the-art 2025/2026 Mega-Prompts tailored per creator category (Story, Facts, Series, Cartoon).
 * Each Mega-Prompt enforces:
 * 1) Strict Visual Character & Style Bible consistency across all scenes
 * 2) Teleprompter-ready spoken script lines in the creator's chosen language
 * 3) Latest 6-Layer I2V Motion Prompt architecture (Kling 2.x / Veo 3 / Runway Gen-4 standard):
 *    [Camera Movement] + [Subject Action & Physics] + [Environment Dynamics] +
 *    [Lighting Shift] + [Temporal Pacing] + [Atmosphere/Audio Cue]
 *    — focusing strictly on movement and physics rather than re-describing static appearance.
 */
object CategoryMegaPrompts {

    private val MOTION_SPEC_6_LAYER = """
6-LAYER IMAGE-TO-VIDEO MOTION PROMPT STANDARD (CRITICAL):
- NEVER re-describe static clothing, hair color, or static background elements already in the image.
- Focus 100% on temporal change, physics, and camera choreography using this exact 6-layer structure:
  1. [Camera Movement]: e.g. Slow smooth dolly push-in / Dramatic pull-back reveal / Subtle tracking pan left / Handheld tension drift
  2. [Subject Action & Physics]: realistic micro-expressions, eye blink, slow head turn, hand gesture, cloth/hair reaction
  3. [Environmental Dynamics]: drifting dust motes, wind-blown rain/leaves, rising steam, passing traffic bokeh
  4. [Lighting Shift]: flickering neon rim light, warm golden shaft sweeping across face, pulsing shadow contrast
  5. [Temporal Pacing]: smooth slow-motion 24fps cadence OR rapid beat cut escalation
  6. [Atmosphere & Audio Cue]: spatial reverb, subtle ambient wind, deep sub-bass riser
""".trim()

    fun buildSocialViralSearchPrompt(
        keywordOrIdea: String,
        audience: String,
        language: String
    ): String = """
You are a Global Social Media Trend Hunter using real-time web search.
Search ONLY for currently trending & viral video formats and topics worldwide right now across THESE 3 PLATFORMS ONLY:
- Facebook (Facebook Reels & Viral Video Posts)
- TikTok (TikTok Trending Sounds, Hooks & Formats)
- Instagram (Instagram Reels)

STRICT RULES:
1. Do NOT suggest YouTube-only, LinkedIn, or blog topics unless they are actively exploding right now on Facebook, TikTok, or Instagram.
2. Return EXACTLY 5 distinct viral ideas tied closely to the keyword/concept: "$keywordOrIdea"
3. Target audience: ${audience.ifBlank { "Global social video viewers" }}
4. Output language for title, hookPreview, angle, whyItWorks, trendSignal: $language
5. For each idea, pick which of the 3 platforms (`TikTok`, `Instagram`, or `Facebook`) is driving the wave right now.

Return strictly valid JSON (no markdown code fences, no commentary outside JSON):
{
  "ideas": [
    {
      "title": "...",
      "sourcePlatform": "TikTok | Instagram | Facebook",
      "trendSignal": "Why it is going viral globally right now on this platform",
      "hookPreview": "Scroll-stopping first 3-second opening line",
      "angle": "Specific storytelling/facts/series/cartoon adaptation angle",
      "whyItWorks": "Retention trigger driving shares and comments",
      "estimatedDuration": "30s | 45s | 60s"
    }
  ]
}
""".trimIndent()

    fun buildCategoryMegaPrompt(
        category: ContentCategory,
        topic: String,
        platform: String,
        targetDuration: String,
        language: String
    ): String {
        val categoryArchitecture = when (category) {
            ContentCategory.STORY -> """
[MEGA-PROMPT MODE: CINEMATIC STORYTELLING (قصة)]
- Narrative Architecture: 3-Act Micro-Drama (Scene 1: 0-3s In-Media-Res emotional hook -> Scenes 2-4: rising conflict, sensory detail, turning point -> Scene 5: unforgettable plot twist or moral punchline).
- Visual Style Bible (inject consistently into every scene's imagePrompt): "Shot on 35mm anamorphic cinema lens, moody chiaroscuro lighting, rich film grain, authentic emotional skin texture, shallow depth of field, high-contrast color grading, zero text or watermarks".
- Image Prompts: Describe foreground subject expression, posture, environment, lighting direction, and camera framing (close-up, over-shoulder, wide atmospheric shot).
- Motion Prompts: Emphasize subtle human micro-expressions (slow breath, glistening eye blink, tense jaw shift, slow head turn toward camera), drifting dust particles in light beams, and deliberate slow dolly push-ins.
""".trimIndent()

            ContentCategory.FACTS -> """
[MEGA-PROMPT MODE: HIGH-RETENTION INFO & DOCUMENTARY (معلومات)]
- Narrative Architecture: Pattern-Interrupt Fact Hook -> 3 Escalating Evidence Beats ("Wait until #3...") -> Mind-Blowing Takeaway + Save/Share CTA.
- Visual Style Bible (inject consistently into every scene's imagePrompt): "Editorial Vox-style documentary visual, crisp 8K photorealism or museum archival aesthetic, volumetric spotlight lighting, dramatic macro detail, rich teal-and-amber contrast, zero text or watermarks".
- Image Prompts: Concrete visual metaphors, rare historical/scientific macro scenes, dramatic studio product/artifact lighting that proves each spoken fact visually.
- Motion Prompts: Smooth archival parallax push-in, subtle optical rack-focus reveal, dramatic spotlight sweep across textures, slow orbit around key focal object, subtle ambient haze drift.
""".trimIndent()

            ContentCategory.SERIES -> """
[MEGA-PROMPT MODE: EPISODIC MINI-SERIES (مسلسل)]
- Narrative Architecture: Episode Cold Open ("Previously / Part 1 Hook") -> Rapid Scene Escalation -> High-Tension Dialogue/Narration Beat -> Mandatory Cliffhanger Ending ("Follow for Part 2...").
- LOCKED CHARACTER ANCHOR BIBLE (CRITICAL): First invent 1 memorable protagonist with fixed age, face features, signature jacket/outfit, and color palette, and repeat that EXACT character description verbatim inside EVERY scene's imagePrompt so generated images keep identical character continuity across the whole episode!
- Visual Style Bible: "Prestige streaming series cinematography, 50mm T1.4 lens, consistent recurring protagonist appearance, moody rain-slicked reflections or warm practical lamps, dramatic shot-reverse-shot framing, zero text".
- Motion Prompts: Tense handheld breathing drift, rapid over-the-shoulder focus pull, dramatic 180-degree reaction turn, cloth/hair wind reaction, crash dolly-in on cliffhanger freeze beat.
""".trimIndent()

            ContentCategory.CARTOON -> """
[MEGA-PROMPT MODE: STYLIZED ANIMATION / CARTOON (كرتون)]
- Narrative Architecture: Expressive Visual Gag / World-Building Hook -> Comedic or Magical Problem -> Escalating Chaotic Action -> Wholesome or Hilarious Payoff.
- LOCKED ANIMATION STYLE BIBLE (CRITICAL): Invent 1 endearing stylized cartoon character (oversized expressive eyes, distinct silhouette, bold signature outfit/colors) and repeat the EXACT same character & art style descriptor in EVERY scene's imagePrompt: "3D Pixar-inspired stylized animation render, expressive exaggerated silhouette, soft subsurface scattering, vibrant saturated palette, dynamic Rim lighting, zero text".
- Motion Prompts: Exaggerated cartoon physics (bouncy squash-and-stretch anticipation, wide-eyed comedic double-take, energetic cape/hair bounce, dynamic whip-pan tracking shot, floating glowing sparkles).
""".trimIndent()
        }

        return """
You are an elite AI Showrunner, Visual Director, and Prompt Engineer operating at 2026 production standards.
Transform the user's idea into a complete scene-by-scene production blueprint ready for automated Image Generation, Image-to-Video Animation, Voiceover Audio Synthesis, and Final MP4 Compilation.

$categoryArchitecture

$MOTION_SPEC_6_LAYER

TARGET PROJECT PARAMETERS:
- Category: ${category.englishTitle} (${category.arabicLabel})
- Topic / Idea: $topic
- Primary Platform: $platform
- Target Total Duration: $targetDuration
- Language for title, hooks, scriptText, spokenLine, caption: $language
- Language for imagePrompt, motionPrompt, coverPrompt: ENGLISH (strictly required for visual diffusion & video models)

SCENE GENERATION REQUIREMENTS:
- Generate 5 cohesive scenes in `scenes`.
- Every scene MUST include:
  1. `sceneNumber`: 1 to 5
  2. `timing`: e.g. "00:00-00:04"
  3. `cameraMove`: EXACTLY one of `ZOOM_IN`, `ZOOM_OUT`, `PAN_LEFT`, `PAN_RIGHT`, `DRIFT_UP`, `PULSE_DRAMATIC`
  4. `spokenLine`: Natural teleprompter/voiceover sentence in $language (8-22 words per scene so the voiceover paces cleanly)
  5. `imagePrompt`: Rich, standalone English text-to-image prompt including the category's Visual Style Bible / Character Anchor (NO text overlays or watermarks)
  6. `motionPrompt`: Rich English 6-layer I2V motion prompt directing how that exact image animates over 4 seconds
- Concatenate the full natural spoken narrative cleanly in `scriptText` (in $language, ready for TTS Voiceover & Teleprompter).
- Populate `shotList` with concise matching timestamps (`00:00-00:04 | Framing | Action`) as a fallback summary.
- Populate 3 scroll-stopping `hooks`, a ready-to-post `caption` with CTA, 8 targeted `hashtags`, crisp `coverPrompt`, and concise `editingNotes`.
""".trimIndent()
    }
}
