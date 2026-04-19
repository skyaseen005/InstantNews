package com.instantnews.newapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.instantnews.newapp.data.model.*
import com.instantnews.newapp.data.repository.NewsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(val repo: NewsRepository) : ViewModel() {

    private val _breaking    = MutableStateFlow<UiState<List<Article>>>(UiState.Loading)
    private val _trending    = MutableStateFlow<UiState<List<Article>>>(UiState.Loading)
    private val _recommended = MutableStateFlow<UiState<List<Article>>>(UiState.Loading)
    private val _catNews     = MutableStateFlow<UiState<List<Article>>>(UiState.Loading)
    private val _brief       = MutableStateFlow<UiState<DailySummary>>(UiState.Empty)

    val breaking:    StateFlow<UiState<List<Article>>> = _breaking
    val trending:    StateFlow<UiState<List<Article>>> = _trending
    val recommended: StateFlow<UiState<List<Article>>> = _recommended
    val catNews:     StateFlow<UiState<List<Article>>> = _catNews
    val brief:       StateFlow<UiState<DailySummary>>  = _brief

    val savedCount = repo.savedCount().stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val categories = repo.categories
    val countries  = repo.countries

    var selectedCategory = "general"

    init { loadAll() }

    fun loadAll() {
        loadBreaking()
        loadTrending()
        loadRecommended()
        loadCategoryNews("general")
    }

    fun loadBreaking() = viewModelScope.launch {
        repo.headlines(country = "us", page = 1).collect { _breaking.value = it }
    }

    fun loadTrending() = viewModelScope.launch {
        repo.trending().collect { _trending.value = it }
    }

    fun loadRecommended() = viewModelScope.launch {
        repo.headlines(country = "us", category = "technology").collect { state ->
            _recommended.value = when (state) {
                is UiState.Success -> UiState.Success(state.data.shuffled().take(10))
                else -> state
            }
        }
    }

    fun loadCategoryNews(cat: String) {
        selectedCategory = cat
        viewModelScope.launch {
            repo.headlines(country = "us", category = cat).collect { _catNews.value = it }
        }
    }

    fun loadCountryNews(code: String) = viewModelScope.launch {
        repo.headlines(country = code).collect { _breaking.value = it }
    }

    fun generateBrief() = viewModelScope.launch {
        _brief.value = UiState.Loading
        val articles = (_breaking.value as? UiState.Success)?.data ?: emptyList()
        if (articles.isEmpty()) { _brief.value = UiState.Error("Load news first"); return@launch }
        val result = repo.dailyBrief(articles)
        _brief.value = if (result.isSuccess) UiState.Success(result.getOrNull()!!)
                       else UiState.Error(result.exceptionOrNull()?.message ?: "AI error")
    }
}
