package com.instantnews.newapp.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat.getColor
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ListAdapter
import com.instantnews.newapp.R
import com.instantnews.newapp.adapter.*
import com.instantnews.newapp.data.model.*
import com.instantnews.newapp.databinding.FragmentHomeBinding
import com.instantnews.newapp.ui.article.ArticleDetailActivity
import com.instantnews.newapp.ui.search.SearchActivity
import com.instantnews.newapp.viewmodel.AiFeaturesViewModel
import com.instantnews.newapp.viewmodel.HomeViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Calendar



@AndroidEntryPoint
class HomeFragment : Fragment() {

    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!
    private val vm: HomeViewModel by viewModels()
    private val aiVm: AiFeaturesViewModel by viewModels()

    private lateinit var breakingAdapter: BreakingAdapter
    private lateinit var trendingAdapter: TrendingAdapter
    private lateinit var recommendedAdapter: ArticleAdapter
    private lateinit var catNewsAdapter: ArticleAdapter
    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var countryAdapter: CountryAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentHomeBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupGreeting()
        setupAdapters()
        observeAll()
        b.swipe.setColorSchemeResources(R.color.red)
        b.swipe.setProgressBackgroundColorSchemeResource(R.color.bg_card)
        b.swipe.setOnRefreshListener { vm.loadAll(); b.swipe.isRefreshing = false }
        b.btnSearch.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }

        b.btnGenerateBrief.setOnClickListener { vm.generateBrief() }
        b.btnRetryBrief.setOnClickListener   { vm.generateBrief() }
    }

    private fun setupGreeting() {
        b.tvGreeting.text = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 0..11  -> "Good Morning ☀️"
            in 12..16 -> "Good Afternoon 🌤️"
            else      -> "Good Evening 🌙"
        }
    }

    private fun setupAdapters() {
        breakingAdapter   = BreakingAdapter { open(it) }
        trendingAdapter   = TrendingAdapter { open(it) }
        recommendedAdapter = ArticleAdapter({ open(it) }, {})
        catNewsAdapter    = ArticleAdapter({ open(it) }, {})

        categoryAdapter = CategoryAdapter(vm.categories) { cat ->
            vm.loadCategoryNews(cat.id)
        }
        countryAdapter = CountryAdapter(vm.countries) { c ->
            vm.loadCountryNews(c.code)
        }

        b.rvBreaking.adapter    = breakingAdapter
        b.rvTrending.adapter    = trendingAdapter
        b.rvRecommended.adapter = recommendedAdapter
        b.rvCatNews.adapter     = catNewsAdapter
        b.rvCategories.adapter  = categoryAdapter
        b.rvCountries.adapter   = countryAdapter

        b.tvSectionBreaking.text    = "🔥 Breaking News"
        b.tvSectionTrending.text    = "📈 Trending Now"
        b.tvSectionCategories.text  = "📚 Categories"
        b.tvSectionRecommended.text = "⭐ Recommended For You"
        b.tvSectionCountries.text   = "🌍 World News"
        // Mood Meter
        b.btnAnalyseMood.setOnClickListener {
            val articles = (vm.breaking.value as? UiState.Success)?.data ?: return@setOnClickListener
            aiVm.analyzeMood(articles)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            aiVm.mood.collectLatest { state ->
                if (state is UiState.Success) {
                    val m = state.data
                    b.tvMoodEmoji.text  = m.moodEmoji
                    b.tvMoodLabel.text  = m.overallMood
                    b.moodBar.progress  = m.score
                    b.moodBar.progressTintList = android.content.res.ColorStateList.valueOf(
                        when {
                            m.score >= 60 -> ContextCompat.getColor(requireContext(), R.color.teal)
                            m.score >= 40 -> ContextCompat.getColor(requireContext(), R.color.gold)
                            else          -> ContextCompat.getColor(requireContext(), R.color.red)
                        }
                    )
                }
            }
        }
    }


    private fun observeAll() {
        viewLifecycleOwner.lifecycleScope.launch {
            vm.breaking.collectLatest { renderList(it, breakingAdapter,
                b.shimmerBreaking, b.rvBreaking) }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            vm.trending.collectLatest { renderList(it, trendingAdapter,
                b.shimmerTrending, b.rvTrending) }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            vm.recommended.collectLatest { renderList(it, recommendedAdapter,
                b.shimmerRecommended, b.rvRecommended) }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            vm.catNews.collectLatest { renderList(it, catNewsAdapter,
                b.shimmerCat, b.rvCatNews) }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            vm.brief.collectLatest { state ->
                when (state) {
                    is UiState.Loading -> {
                        b.layoutBriefIdle.visibility    = View.GONE
                        b.layoutBriefLoading.visibility = View.VISIBLE
                        b.layoutBriefContent.visibility = View.GONE
                        b.layoutBriefError.visibility   = View.GONE
                    }
                    is UiState.Success -> {
                        b.layoutBriefIdle.visibility    = View.GONE
                        b.layoutBriefLoading.visibility = View.GONE
                        b.layoutBriefContent.visibility = View.VISIBLE
                        b.layoutBriefError.visibility   = View.GONE
                        b.tvBriefDate.text     = state.data.date
                        b.tvBriefHeadline.text = state.data.headline
                        b.tvBriefSummary.text  = state.data.summary
                        b.layoutTakeaways.removeAllViews()
                        state.data.topStories.forEach { bullet ->
                            val tv = TextView(requireContext()).apply {
                                text = "• $bullet"
                                setTextColor(resources.getColor(R.color.text_secondary, null))
                                textSize = 13f; setPadding(0,4,0,4)
                            }
                            b.layoutTakeaways.addView(tv)
                        }
                    }
                    is UiState.Error -> {
                        b.layoutBriefIdle.visibility    = View.GONE
                        b.layoutBriefLoading.visibility = View.GONE
                        b.layoutBriefContent.visibility = View.GONE
                        b.layoutBriefError.visibility   = View.VISIBLE
                    }
                    else -> {
                        b.layoutBriefIdle.visibility    = View.VISIBLE
                        b.layoutBriefLoading.visibility = View.GONE
                        b.layoutBriefContent.visibility = View.GONE
                        b.layoutBriefError.visibility   = View.GONE
                    }
                }
            }
        }
    }

    private fun <T> renderList(
        state: UiState<List<T>>,
        adapter: ListAdapter<T, *>,
        shimmer: com.facebook.shimmer.ShimmerFrameLayout,
        rv: androidx.recyclerview.widget.RecyclerView
    ) where T : Any {
        @Suppress("UNCHECKED_CAST")
        val la = adapter as? androidx.recyclerview.widget.ListAdapter<T, *>
        when (state) {
            is UiState.Loading -> { shimmer.startShimmer(); shimmer.visibility = View.VISIBLE; rv.visibility = View.GONE }
            is UiState.Success -> { shimmer.stopShimmer(); shimmer.visibility = View.GONE; rv.visibility = View.VISIBLE
                (adapter as? BreakingAdapter)?.submitList(state.data as? List<com.instantnews.newapp.data.model.Article>)
                (adapter as? TrendingAdapter)?.submitList(state.data as? List<com.instantnews.newapp.data.model.Article>)
                (adapter as? ArticleAdapter)?.submitList(state.data as? List<com.instantnews.newapp.data.model.Article>) }
            else -> { shimmer.stopShimmer(); shimmer.visibility = View.GONE }
        }
    }

    private fun open(a: Article) = startActivity(
        Intent(requireContext(), ArticleDetailActivity::class.java)
            .putExtra("article", a))

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
