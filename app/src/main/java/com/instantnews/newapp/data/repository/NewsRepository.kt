package com.instantnews.newapp.data.repository

import android.util.Log
import com.instantnews.newapp.BuildConfig
import com.instantnews.newapp.data.api.GroqApiService


import com.instantnews.newapp.data.api.NewsApiService
import com.instantnews.newapp.data.db.ArticleDao
import com.instantnews.newapp.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NewsRepository @Inject constructor(
    private val newsApi: NewsApiService,
    private val aiApi: GroqApiService,
    private val dao: ArticleDao
) {
    private val key get() = BuildConfig.NEWS_API_KEY

    /* ── Headlines ──────────────────────────────────────── */
    fun headlines(country: String = "us", category: String? = null, page: Int = 1)
            : Flow<UiState<List<Article>>> = apiFlow {
        newsApi.getTopHeadlines(country, category, page = page, apiKey = key)
            .body()?.articles
            ?.filter { it.url != null }
            ?.map { it.toArticle(category, country) }
            ?: emptyList()
    }

    /* ── Trending ───────────────────────────────────────── */
    fun trending(): Flow<UiState<List<Article>>> = apiFlow {
        newsApi.getTrending(apiKey = key)
            .body()?.articles
            ?.filter { it.url != null }
            ?.map { it.toArticle("trending", null) }
            ?: emptyList()
    }

    /* ── Search ─────────────────────────────────────────── */
    fun search(q: String, sortBy: String = "relevancy", from: String? = null, page: Int = 1)
            : Flow<UiState<List<Article>>> = apiFlow {
        newsApi.searchArticles(q, sortBy = sortBy, from = from, page = page, apiKey = key)
            .body()?.articles
            ?.filter { it.url != null }
            ?.map { it.toArticle() }
            ?: emptyList()
    }

    suspend fun dailyBrief(articles: List<Article>): Result<DailySummary> = runCatching {

        val headlines = articles.take(10).joinToString("\n") { "- ${it.title}" }
        val today = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date())

        val prompt = """
        Generate a real news summary from these headlines:

        $headlines

        STRICT RULES:
        - Do NOT write placeholders
        - Do NOT repeat instructions
        - Output MUST follow format

        FORMAT:

        HEADLINE: <real headline>
        SUMMARY: <exactly 2 sentences>
        TAKEAWAYS:
        • <real key point>
        • <real key point>
        • <real key point>
    """.trimIndent()

        val response = aiApi.createResponse(
            GroqRequest(
                model = "llama-3.1-8b-instant",
                input = prompt,
                temperature = 0.3
            )
        )

        if (!response.isSuccessful) {
            val error = response.errorBody()?.string() ?: "API Error"
            Log.e("AI_ERROR", error)
            throw Exception(error)
        }

        val body = response.body()

        // ✅ FIXED PARSING (VERY IMPORTANT)
        val text = body?.output_text
            ?: body?.output
                ?.flatMap { it.content ?: emptyList() }?.firstNotNullOfOrNull { it.text }

        if (text.isNullOrBlank()) {
            Log.e("AI_ERROR", body.toString())
            throw Exception("Empty AI response")
        }

        // ✅ SAFE EXTRACTION
        val headline = text.substringAfter("HEADLINE:", "")
            .substringBefore("\n")
            .trim()

        val summary = text.substringAfter("SUMMARY:", "")
            .substringBefore("TAKEAWAYS:")
            .trim()

        val points = text.substringAfter("TAKEAWAYS:", "")
            .lines()
            .map { it.trim() }
            .filter { it.startsWith("•") }
            .map { it.replace("•", "").trim() }

        // ✅ FALLBACK (IMPORTANT)
        if (headline.isBlank() || summary.isBlank() || points.isEmpty()) {
            return@runCatching DailySummary(
                date = today,
                headline = "Today's Top News",
                summary = "Here are the most important updates for today.",
                topStories = listOf("Unable to generate AI summary properly.")
            )
        }

        DailySummary(
            date = today,
            headline = headline,
            summary = summary,
            topStories = points
        )
    }
    /* ── AI Article Summary ─────────────────────────────── */
    suspend fun summarise(article: Article): Result<String> = runCatching {

        val prompt = """
        Summarise the following news article into EXACTLY 3 bullet points.

        STRICT RULES:
        - Each point must start with "•"
        - Each point must be a full sentence
        - Do NOT return numbers or placeholders
        - Do NOT return anything except 3 bullet points

        Article:
        Title: ${article.title}
        Description: ${article.description}
        Content: ${article.content?.take(800)}
    """.trimIndent()

        val response = aiApi.createResponse(
            GroqRequest(
                model = "llama-3.1-8b-instant",   // ✅ FIXED MODEL
                input = prompt,
                temperature = 0.3
            )
        )

        if (!response.isSuccessful) {
            val error = response.errorBody()?.string() ?: "API Error"
            Log.e("AI_ERROR", error)
            throw Exception(error)
        }

        val body = response.body()

        val text = body?.output_text
            ?: body?.output
                ?.flatMap { it.content ?: emptyList() }
                ?.firstNotNullOfOrNull { it.text }

        if (text.isNullOrBlank()) {
            Log.e("AI_ERROR", body.toString())
            error("Empty AI response")
        }

        text



        text.trim()   // ✅ RETURN RESULT
    }
    /* ── Saved / Room ───────────────────────────────────── */
    suspend fun save(article: Article)   = dao.insert(article.copy(isSaved = true, savedAt = System.currentTimeMillis()))
    suspend fun unsave(url: String)      = dao.deleteByUrl(url)
    fun savedArticles(): Flow<List<Article>> = dao.getAll()
    fun isSaved(url: String): Flow<Boolean>  = dao.isSaved(url)
    fun savedCount(): Flow<Int>              = dao.count()
    fun searchSaved(q: String): Flow<List<Article>> = dao.search(q)

    /* ── Static data ────────────────────────────────────── */
    val categories = listOf(
        Category("general",       "General",       "📰"),
        Category("technology",    "Technology",    "💻"),
        Category("business",      "Business",      "📈"),
        Category("science",       "Science",       "🔬"),
        Category("health",        "Health",        "❤️"),
        Category("sports",        "Sports",        "⚽"),
        Category("entertainment", "Entertainment", "🎬")
    )
    val countries = listOf(
        Country(Name("India"), "in", Flags("https://flagcdn.com/w320/in.png")),
        Country(Name("United States"), "us", Flags("https://flagcdn.com/w320/us.png")),
        Country(Name("United Kingdom"), "gb", Flags("https://flagcdn.com/w320/gb.png"))
    )
    /* ── Helper ─────────────────────────────────────────── */
    private fun <T> apiFlow(block: suspend () -> List<T>): Flow<UiState<List<T>>> = flow {
        emit(UiState.Loading)
        try {
            val result = block()
            emit(if (result.isEmpty()) UiState.Empty else UiState.Success(result))
        } catch (e: Exception) {
            emit(UiState.Error(e.message ?: "Network error"))
        }
    }
}
