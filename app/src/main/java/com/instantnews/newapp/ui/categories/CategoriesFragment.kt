package com.instantnews.newapp.ui.categories

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.instantnews.newapp.adapter.ArticleAdapter
import com.instantnews.newapp.adapter.CategoryAdapter
import com.instantnews.newapp.data.model.Article
import com.instantnews.newapp.data.model.UiState
import com.instantnews.newapp.databinding.FragmentCategoriesBinding
import com.instantnews.newapp.ui.article.ArticleDetailActivity
import com.instantnews.newapp.viewmodel.HomeViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CategoriesFragment : Fragment() {
    private var _b: FragmentCategoriesBinding? = null
    private val b get() = _b!!
    private val vm: HomeViewModel by viewModels()
    private lateinit var adapter: ArticleAdapter
    private lateinit var catAdapter: CategoryAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentCategoriesBinding.inflate(i, c, false); return b.root
    }
    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(v, s)
        adapter = ArticleAdapter({ open(it) }, {})
        b.rvArticles.adapter = adapter

        catAdapter = CategoryAdapter(vm.categories) { cat ->
            b.tvSelected.text = "Showing: ${cat.name}"
            vm.loadCategoryNews(cat.id)
        }
        b.rvCategories.adapter = catAdapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.lifecycle.repeatOnLifecycle(
                androidx.lifecycle.Lifecycle.State.STARTED
            ) {
                vm.catNews.collectLatest { state ->
                    when (state) {
                        is UiState.Loading -> {
                            b.shimmer.startShimmer()
                            b.shimmer.visibility = View.VISIBLE
                            b.rvArticles.visibility = View.GONE
                        }
                        is UiState.Success -> {
                            b.shimmer.stopShimmer()
                            b.shimmer.visibility = View.GONE
                            b.rvArticles.visibility = View.VISIBLE
                            adapter.submitList(state.data)
                        }
                        is UiState.Error -> {
                            b.shimmer.stopShimmer()
                            b.shimmer.visibility = View.GONE
                        }


                        else -> {

                        }
                    }
                }
            }
        }
        vm.loadCategoryNews("general")
    }
    private fun open(a: Article) = startActivity(Intent(requireContext(), ArticleDetailActivity::class.java).putExtra("article", a))
    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
