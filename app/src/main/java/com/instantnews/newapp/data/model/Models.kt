package com.instantnews.newapp.data.model

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

/* ── NewsAPI response ─────────────────────────────────────── */
data class NewsResponse(
    val status: String = "",
    val totalResults: Int = 0,
    val articles: List<Article> = emptyList()
)

/* ── Core Article (also Room entity for saved) ───────────── */
@Parcelize
@Entity(tableName = "saved_articles")
data class Article(
    @PrimaryKey val url: String,
    val title: String?       = null,
    val description: String? = null,
    val content: String?     = null,
    val author: String?      = null,
    val urlToImage: String?  = null,
    val publishedAt: String? = null,
    val sourceName: String?  = null,   // flattened from Source.name
    val sourceId: String?    = null,
    val category: String?    = null,
    val country: String?     = null,
    var isSaved: Boolean     = false,
    var aiSummary: String?   = null,
    var savedAt: Long        = 0L
) : Parcelable

/* ── NewsAPI Source (NOT stored in Room, used in API only) ── */
data class ApiSource(val id: String?, val name: String?)
data class ApiArticle(
    val url: String?,
    val title: String?,
    val description: String?,
    val content: String?,
    val author: String?,
    val urlToImage: String?,
    val publishedAt: String?,
    val source: ApiSource?
) {
    fun toArticle(category: String? = null, country: String? = null) = Article(
        url         = url ?: "",
        title       = title,
        description = description,
        content     = content,
        author      = author,
        urlToImage  = urlToImage,
        publishedAt = publishedAt,
        sourceName  = source?.name,
        sourceId    = source?.id,
        category    = category,
        country     = country
    )
}
data class ApiNewsResponse(
    val status: String = "",
    val totalResults: Int = 0,
    val articles: List<ApiArticle> = emptyList()
)

/* ── AI Daily Summary ─────────────────────────────────────── */
data class DailySummary(
    val date: String,
    val headline: String,
    val summary: String,
    val topStories: List<String>
)

/* ── Static data models ───────────────────────────────────── */
data class Category(val id: String, val name: String, val emoji: String)


/* ── Anthropic API ────────────────────────────────────────── */
// REQUEST
data class GroqRequest(
    val model: String = "llama-3.1-8b-instant",
    val input: String,          // ✅ must be passed dynamically
    val temperature: Double = 0.3
)
data class GroqResponse(
    val output_text: String? = null,
    val output: List<GroqOutput>? = null
)

data class GroqOutput(
    val content: List<GroqContent>? = null
)
data class GrokMessage(
    val role: String,
    val content: String
)

data class GroqContent(
    val text: String? = null
)

data class Choice(
    val message: GroqContent
)
/* ── UI State ─────────────────────────────────────────────── */
sealed class UiState<out T> {
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
    object Empty : UiState<Nothing>()
}


// ── ADD THESE AT THE BOTTOM OF Models.kt ──────────────────────

data class BiasResult(
    val score: Int,          // -100 (far left) to +100 (far right)
    val label: String,       // "Left", "Center-Left", "Center", "Center-Right", "Right"
    val explanation: String,
    val emotionalScore: Int  // 0-100, how emotionally charged
)

data class DebateResult(
    val topic: String,
    val proPoints: List<String>,
    val conPoints: List<String>,
    val verdict: String
)

data class TimelineEvent(
    val date: String,
    val headline: String,
    val summary: String
)

data class NewsTimeline(
    val topic: String,
    val events: List<TimelineEvent>
)

data class MoodMeter(
    val overallMood: String,    // "Optimistic", "Tense", "Neutral", "Concerning"
    val score: Int,              // 0-100 (0=very negative, 100=very positive)
    val dominantThemes: List<String>,
    val moodEmoji: String
)

data class KeywordAlert(
    val id: Long = System.currentTimeMillis(),
    val keyword: String,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

data class ChatMessage(
    val role: String,   // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)