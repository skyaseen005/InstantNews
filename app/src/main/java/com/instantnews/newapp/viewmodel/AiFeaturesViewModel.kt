package com.instantnews.newapp.viewmodel


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.instantnews.newapp.data.model.*
import com.instantnews.newapp.data.repository.AiFeatureRepository
import com.instantnews.newapp.data.repository.NewsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AiFeaturesViewModel @Inject constructor(
    private val aiRepo: AiFeatureRepository,
    private val newsRepo: NewsRepository
) : ViewModel() {

    private val _bias = MutableStateFlow<UiState<BiasResult>>(UiState.Empty)
    val bias: StateFlow<UiState<BiasResult>> = _bias

    // ── Debate ────────────────────────────────────────────────
    private val _debate = MutableStateFlow<UiState<DebateResult>>(UiState.Empty)
    val debate: StateFlow<UiState<DebateResult>> = _debate

    // ── Timeline ──────────────────────────────────────────────
    private val _timeline = MutableStateFlow<UiState<NewsTimeline>>(UiState.Empty)
    val timeline: StateFlow<UiState<NewsTimeline>> = _timeline

    // ── Mood ──────────────────────────────────────────────────
    private val _mood = MutableStateFlow<UiState<MoodMeter>>(UiState.Empty)
    val mood: StateFlow<UiState<MoodMeter>> = _mood

    // ── Chat ──────────────────────────────────────────────────
    private val _chat = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chat: StateFlow<List<ChatMessage>> = _chat

    private val _chatLoading = MutableStateFlow(false)
    val chatLoading: StateFlow<Boolean> = _chatLoading

    // ── Alerts ───────────────────────────────────────────────
    private val _alerts = MutableStateFlow<List<KeywordAlert>>(emptyList())
    val alerts: StateFlow<List<KeywordAlert>> = _alerts

    fun detectBias(article: Article) = viewModelScope.launch {
        _bias.value = UiState.Loading
        val r = aiRepo.detectBias(article)
        _bias.value = if (r.isSuccess) UiState.Success(r.getOrNull()!!)
        else UiState.Error(r.exceptionOrNull()?.message ?: "Failed")
    }

    fun generateDebate(article: Article) = viewModelScope.launch {
        _debate.value = UiState.Loading
        val r = aiRepo.generateDebate(article)
        _debate.value = if (r.isSuccess) UiState.Success(r.getOrNull()!!)
        else UiState.Error(r.exceptionOrNull()?.message ?: "Failed")
    }

    fun buildTimeline(topic: String, articles: List<Article>) = viewModelScope.launch {
        _timeline.value = UiState.Loading
        val r = aiRepo.buildTimeline(topic, articles)
        _timeline.value = if (r.isSuccess) UiState.Success(r.getOrNull()!!)
        else UiState.Error(r.exceptionOrNull()?.message ?: "Failed")
    }

    fun analyzeMood(articles: List<Article>) = viewModelScope.launch {
        _mood.value = UiState.Loading
        val r = aiRepo.analyzeMood(articles)
        _mood.value = if (r.isSuccess) UiState.Success(r.getOrNull()!!)
        else UiState.Error(r.exceptionOrNull()?.message ?: "Failed")
    }

    fun sendChatMessage(article: Article, message: String) = viewModelScope.launch {
        val userMsg = ChatMessage("user", message)
        _chat.value = _chat.value + userMsg
        _chatLoading.value = true

        val r = aiRepo.chatAboutArticle(article, _chat.value, message)
        _chatLoading.value = false
        if (r.isSuccess) {
            _chat.value = _chat.value + ChatMessage("assistant", r.getOrNull()!!)
        }
    }

    fun clearChat() { _chat.value = emptyList() }

    // ── Keyword Alerts ────────────────────────────────────────
    fun addAlert(keyword: String) {
        if (keyword.isBlank()) return
        if (_alerts.value.any { it.keyword.equals(keyword, ignoreCase = true) }) return
        _alerts.value = _alerts.value + KeywordAlert(keyword = keyword.trim())
    }

    fun removeAlert(id: Long) {
        _alerts.value = _alerts.value.filter { it.id != id }
    }

    fun toggleAlert(id: Long) {
        _alerts.value = _alerts.value.map {
            if (it.id == id) it.copy(isActive = !it.isActive) else it
        }
    }
}