package com.instantnews.newapp.ui.search

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.chip.Chip
import com.instantnews.newapp.R
import com.instantnews.newapp.adapter.ArticleAdapter
import com.instantnews.newapp.adapter.HistoryAdapter
import com.instantnews.newapp.data.model.Article
import com.instantnews.newapp.data.model.UiState
import com.instantnews.newapp.databinding.ActivitySearchBinding
import com.instantnews.newapp.ui.article.ArticleDetailActivity
import com.instantnews.newapp.viewmodel.SearchViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SearchActivity : AppCompatActivity() {
    private lateinit var b: ActivitySearchBinding
    private val vm: SearchViewModel by viewModels()
    private lateinit var resultsAdapter: ArticleAdapter
    private lateinit var historyAdapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(b.root)

        resultsAdapter = ArticleAdapter({ openArticle(it) }, {})
        historyAdapter = HistoryAdapter { q -> b.etSearch.setText(q); doSearch(q) }
        b.rvResults.adapter = resultsAdapter
        b.rvHistory.adapter = historyAdapter

        b.btnBack.setOnClickListener { finish() }
        b.btnClear.setOnClickListener { b.etSearch.setText("") }

        b.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b2: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b2: Int, c: Int) {
                val q = s?.toString() ?: ""
                b.btnClear.visibility = if (q.isNotEmpty()) View.VISIBLE else View.GONE
                if (q.length >= 2) { showResults(); doSearch(q) } else showSuggestions()
            }
        })
        b.etSearch.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_SEARCH) { doSearch(b.etSearch.text.toString()); true } else false
        }

        // Sort chips
        b.chipRelevancy.setOnCheckedChangeListener { _, c -> if (c) { vm.currentSortBy = "relevancy"; doSearch(b.etSearch.text.toString()) } }
        b.chipLatest.setOnCheckedChangeListener    { _, c -> if (c) { vm.currentSortBy = "publishedAt"; doSearch(b.etSearch.text.toString()) } }
        b.chipPopular.setOnCheckedChangeListener   { _, c -> if (c) { vm.currentSortBy = "popularity"; doSearch(b.etSearch.text.toString()) } }

        // Trending topic chips
        vm.suggestions.forEach { topic ->
            b.flexTopics.addView(Chip(this).apply {
                text = topic
                setChipBackgroundColorResource(R.color.bg_chip)
                setTextColor(getColor(R.color.text_secondary))
                isCheckable = false
                setOnClickListener { b.etSearch.setText(topic); doSearch(topic); showResults() }
            })
        }

        b.tvClearHistory.setOnClickListener { vm.clearHistory(); historyAdapter.submit(emptyList()) }

        lifecycleScope.launch {
            vm.history.collectLatest { historyAdapter.submit(it) }
        }
        lifecycleScope.launch {
            vm.results.collectLatest { state ->
                when (state) {
                    is UiState.Loading -> { b.shimmer.startShimmer(); b.shimmer.visibility = View.VISIBLE; b.rvResults.visibility = View.GONE; b.layoutEmpty.visibility = View.GONE }
                    is UiState.Success -> { b.shimmer.stopShimmer(); b.shimmer.visibility = View.GONE; b.rvResults.visibility = View.VISIBLE; b.layoutEmpty.visibility = View.GONE
                        resultsAdapter.submitList(state.data)
                        b.tvCount.text = "${state.data.size} results for \"${vm.currentQuery}\"" }
                    is UiState.Empty   -> { b.shimmer.stopShimmer(); b.shimmer.visibility = View.GONE; b.rvResults.visibility = View.GONE; b.layoutEmpty.visibility = View.VISIBLE }
                    is UiState.Error   -> { b.shimmer.stopShimmer(); b.shimmer.visibility = View.GONE; b.rvResults.visibility = View.GONE; b.layoutEmpty.visibility = View.VISIBLE }
                }
            }
        }

        b.etSearch.requestFocus()
        (getSystemService(InputMethodManager::class.java))
            .showSoftInput(b.etSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun doSearch(q: String) { if (q.isNotBlank()) vm.search(q, vm.currentSortBy) }
    private fun showResults()     { b.layoutSuggestions.visibility = View.GONE;    b.layoutResults.visibility = View.VISIBLE }
    private fun showSuggestions() { b.layoutSuggestions.visibility = View.VISIBLE; b.layoutResults.visibility = View.GONE }
    private fun openArticle(a: Article) = startActivity(Intent(this, ArticleDetailActivity::class.java).putExtra("article", a))
}
