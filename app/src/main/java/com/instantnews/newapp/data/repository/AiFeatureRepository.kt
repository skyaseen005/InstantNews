package com.instantnews.newapp.data.repository


import com.instantnews.newapp.data.api.GroqApiService
import com.instantnews.newapp.data.model.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiFeatureRepository @Inject constructor(
    private val ai: GroqApiService
) {

    // ── Bias Detector ────────────────────────────────────────
    suspend fun detectBias(article: Article): Result<BiasResult> = runCatching {
        val prompt = """
            Analyse the political bias of this news article objectively.
            
            Title: ${article.title}
            Source: ${article.sourceName}
            Content: ${article.content?.take(600)}
            
            Reply in EXACTLY this format:
            SCORE: <number from -100 to 100, negative=left, positive=right>
            LABEL: <one of: Left, Center-Left, Center, Center-Right, Right>
            EMOTIONAL: <number 0-100 for emotional charge level>
            EXPLANATION: <one sentence explaining the bias indicators>
        """.trimIndent()

        val text = callAi(prompt)
        BiasResult(
            score       = text.lineValue("SCORE").toIntOrNull() ?: 0,
            label       = text.lineValue("LABEL").ifEmpty { "Center" },
            emotionalScore = text.lineValue("EMOTIONAL").toIntOrNull() ?: 50,
            explanation = text.lineValue("EXPLANATION")
        )
    }

    // ── Debate Mode ──────────────────────────────────────────
    suspend fun generateDebate(article: Article): Result<DebateResult> = runCatching {
        val prompt = """
            Based on this news article, generate a balanced debate with 3 points for each side.
            
            Title: ${article.title}
            Description: ${article.description}
            
            Reply in EXACTLY this format:
            TOPIC: <debate topic in one sentence>
            PRO1: <argument supporting the main position>
            PRO2: <argument supporting the main position>
            PRO3: <argument supporting the main position>
            CON1: <counter-argument>
            CON2: <counter-argument>
            CON3: <counter-argument>
            VERDICT: <one balanced closing sentence>
        """.trimIndent()

        val text = callAi(prompt)
        DebateResult(
            topic     = text.lineValue("TOPIC"),
            proPoints = listOf(
                text.lineValue("PRO1"),
                text.lineValue("PRO2"),
                text.lineValue("PRO3")
            ).filter { it.isNotBlank() },
            conPoints = listOf(
                text.lineValue("CON1"),
                text.lineValue("CON2"),
                text.lineValue("CON3")
            ).filter { it.isNotBlank() },
            verdict   = text.lineValue("VERDICT")
        )
    }

    // ── News Timeline ────────────────────────────────────────
    suspend fun buildTimeline(topic: String, articles: List<Article>): Result<NewsTimeline> = runCatching {
        val headlines = articles.take(10)
            .sortedBy { it.publishedAt }
            .joinToString("\n") { "[${it.publishedAt?.take(10)}] ${it.title}" }

        val prompt = """
            Based on these news headlines about "$topic", create a chronological story timeline.
            
            Headlines:
            $headlines
            
            Create exactly 4 timeline events. Format each as:
            EVENT: <date in MMM DD format>
            HEADLINE: <what happened>
            SUMMARY: <one sentence context>
            ---
        """.trimIndent()

        val text = callAi(prompt)
        val blocks = text.split("---").filter { it.contains("EVENT:") }
        NewsTimeline(
            topic  = topic,
            events = blocks.map { block ->
                TimelineEvent(
                    date     = block.lineValue("EVENT"),
                    headline = block.lineValue("HEADLINE"),
                    summary  = block.lineValue("SUMMARY")
                )
            }
        )
    }

    // ── Mood Meter ───────────────────────────────────────────
    suspend fun analyzeMood(articles: List<Article>): Result<MoodMeter> = runCatching {
        val headlines = articles.take(15).joinToString("\n") { "- ${it.title}" }

        val prompt = """
            Analyse the overall mood and sentiment of today's news based on these headlines:
            $headlines
            
            Reply in EXACTLY this format:
            MOOD: <one word: Optimistic, Tense, Neutral, Concerning, Hopeful, Alarming>
            SCORE: <0-100 where 0=very negative, 100=very positive>
            EMOJI: <single emoji representing today's mood>
            THEME1: <dominant theme in 2-3 words>
            THEME2: <second theme in 2-3 words>
            THEME3: <third theme in 2-3 words>
        """.trimIndent()

        val text = callAi(prompt)
        MoodMeter(
            overallMood    = text.lineValue("MOOD"),
            score          = text.lineValue("SCORE").toIntOrNull() ?: 50,
            moodEmoji      = text.lineValue("EMOJI"),
            dominantThemes = listOf(
                text.lineValue("THEME1"),
                text.lineValue("THEME2"),
                text.lineValue("THEME3")
            ).filter { it.isNotBlank() }
        )
    }

    // ── Article Chat ─────────────────────────────────────────
    suspend fun chatAboutArticle(
        article: Article,
        history: List<ChatMessage>,
        userMessage: String
    ): Result<String> = runCatching {

        val context = """
        You are a helpful news assistant.
        Answer concisely (2–3 sentences max).

        Article Title: ${article.title}
        Article Content: ${article.description} ${article.content?.take(500)}
    """.trimIndent()

        // ✅ Convert messages → single prompt
        val conversation = StringBuilder()
        conversation.append("$context\n\n")

        history.takeLast(6).forEach {
            conversation.append("${it.role.uppercase()}: ${it.content}\n")
        }

        conversation.append("USER: $userMessage\n")
        conversation.append("ASSISTANT:")

        val response = ai.createResponse(
            GroqRequest(
                model = "llama-3.1-8b-instant",
                input = conversation.toString(),
                temperature = 0.5
            )
        )

        if (!response.isSuccessful) {
            throw Exception(response.errorBody()?.string() ?: "API Error")
        }

        val body = response.body()

        val text = body?.output_text
            ?: body?.output
                ?.flatMap { it.content ?: emptyList() }
                ?.mapNotNull { it.text }
                ?.firstOrNull()

        text ?: error("Empty response")
    }

    // ── Private helper ───────────────────────────────────────
    private suspend fun callAi(prompt: String): String {

        val response = ai.createResponse(
            GroqRequest(
                model = "llama-3.1-8b-instant",
                input = prompt,
                temperature = 0.3
            )
        )

        if (!response.isSuccessful) {
            throw Exception(response.errorBody()?.string() ?: "API Error")
        }

        val body = response.body()

        val text = body?.output_text
            ?: body?.output
                ?.flatMap { it.content ?: emptyList() }
                ?.mapNotNull { it.text }
                ?.firstOrNull()

        return text ?: error("Empty AI response")
    }
    private fun String.lineValue(key: String): String =
        lines().firstOrNull { it.startsWith("$key:") }
            ?.substringAfter("$key:")?.trim() ?: ""
}