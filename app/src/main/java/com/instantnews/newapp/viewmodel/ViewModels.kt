package com.instantnews.newapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.instantnews.newapp.data.model.*
import com.instantnews.newapp.data.repository.NewsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject

// ── Search ────────────────────────────────────────────────────
@HiltViewModel
class SearchViewModel @Inject constructor(private val repo: NewsRepository) : ViewModel() {

    private val _results = MutableStateFlow<UiState<List<Article>>>(UiState.Empty)
    val results: StateFlow<UiState<List<Article>>> = _results

    val history = MutableStateFlow<List<String>>(emptyList())

    var currentQuery  = ""
    var currentSortBy = "relevancy"
    var currentFrom: String? = null

    private var job: Job? = null

    fun search(q: String, sortBy: String = "relevancy", from: String? = null) {
        if (q.isBlank()) { _results.value = UiState.Empty; return }
        currentQuery  = q
        currentSortBy = sortBy
        currentFrom   = from
        job?.cancel()
        job = viewModelScope.launch {
            delay(400)
            repo.search(q, sortBy, from).collect { _results.value = it }
        }
        if (!history.value.contains(q))
            history.value = (listOf(q) + history.value).take(8)
    }

    fun clearHistory() { history.value = emptyList() }

    val suggestions = listOf(
        "Artificial Intelligence","Climate Change","Bitcoin","Stock Market",
        "SpaceX","Elections","Ukraine","Tesla","World Cup","Science"
    )
}

// ── Saved ─────────────────────────────────────────────────────
@HiltViewModel
class SavedViewModel @Inject constructor(private val repo: NewsRepository) : ViewModel() {
    val articles = repo.savedArticles().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val count    = repo.savedCount().stateIn(viewModelScope, SharingStarted.Lazily, 0)
    fun unsave(url: String) = viewModelScope.launch { repo.unsave(url) }
    fun searchSaved(q: String) = repo.searchSaved(q)
}

// ── Article Detail ────────────────────────────────────────────
@HiltViewModel
class ArticleViewModel @Inject constructor(private val repo: NewsRepository) : ViewModel() {

    private val _summary  = MutableStateFlow<UiState<String>>(UiState.Empty)
    private val _saved    = MutableStateFlow(false)
    private val _reported = MutableStateFlow(false)

    val summary:  StateFlow<UiState<String>> = _summary
    val saved:    StateFlow<Boolean>         = _saved
    val reported: StateFlow<Boolean>         = _reported

    fun watchSaved(url: String) = viewModelScope.launch {
        repo.isSaved(url).collect { _saved.value = it }
    }

    fun toggleSave(article: Article) = viewModelScope.launch {
        if (_saved.value) repo.unsave(article.url) else repo.save(article)
    }

    fun getSummary(article: Article) = viewModelScope.launch {
        _summary.value = UiState.Loading
        val r = repo.summarise(article)
        _summary.value = if (r.isSuccess) UiState.Success(r.getOrNull()!!)
                         else UiState.Error(r.exceptionOrNull()?.message ?: "AI error")
    }

    fun report() = viewModelScope.launch { _reported.value = true }
}
