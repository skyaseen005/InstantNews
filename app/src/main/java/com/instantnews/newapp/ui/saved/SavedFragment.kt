package com.instantnews.newapp.ui.saved

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.instantnews.newapp.adapter.ArticleAdapter
import com.instantnews.newapp.data.model.Article
import com.instantnews.newapp.databinding.FragmentSavedBinding
import com.instantnews.newapp.ui.article.ArticleDetailActivity
import com.instantnews.newapp.viewmodel.SavedViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SavedFragment : Fragment() {
    private var _b: FragmentSavedBinding? = null
    private val b get() = _b!!
    private val vm: SavedViewModel by viewModels()
    private lateinit var adapter: ArticleAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentSavedBinding.inflate(i, c, false); return b.root
    }
    override fun onViewCreated(v: View, s: Bundle?) {
        super.onViewCreated(v, s)
        adapter = ArticleAdapter({ open(it) }, { vm.unsave(it.url) })
        b.rvSaved.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            vm.articles.collectLatest { list ->
                adapter.submitList(list)
                b.layoutEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                b.rvSaved.visibility     = if (list.isEmpty()) View.GONE   else View.VISIBLE
                b.tvCount.text = "${list.size} article${if (list.size != 1) "s" else ""} saved"
            }
        }
        b.btnSearchSaved.setOnClickListener {
            b.cardSearch.visibility = if (b.cardSearch.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        b.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b2: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b2: Int, c: Int) {
                val q = s?.toString() ?: ""
                if (q.isNotEmpty()) viewLifecycleOwner.lifecycleScope.launch {
                    vm.searchSaved(q).collectLatest { adapter.submitList(it) }
                }
            }
        })
    }
    private fun open(a: Article) = startActivity(Intent(requireContext(), ArticleDetailActivity::class.java).putExtra("article", a))
    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
