package com.instantnews.newapp.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.instantnews.newapp.R
import com.instantnews.newapp.data.model.Article
import com.instantnews.newapp.data.model.Category

import com.instantnews.newapp.databinding.*
import com.instantnews.newapp.utils.TimeUtils

private val ARTICLE_DIFF = object : DiffUtil.ItemCallback<Article>() {
    override fun areItemsTheSame(a: Article, b: Article) = a.url == b.url
    override fun areContentsTheSame(a: Article, b: Article) = a == b
}

class BreakingAdapter(private val onClick: (Article) -> Unit)
    : ListAdapter<Article, BreakingAdapter.VH>(ARTICLE_DIFF) {

    inner class VH(val b: ItemBreakingCardBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemBreakingCardBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, i: Int) {
        val a = getItem(i)
        h.b.tvTitle.text  = a.title ?: ""
        h.b.tvSource.text = a.sourceName?.uppercase() ?: ""
        h.b.tvTime.text   = TimeUtils.timeAgo(a.publishedAt)
        Glide.with(h.b.root).load(a.urlToImage).centerCrop()
            .placeholder(R.color.bg_card2).into(h.b.imgArticle)
        h.b.root.setOnClickListener { onClick(a) }
    }
}

// ── Trending (ranked list) ────────────────────────────────────
class TrendingAdapter(private val onClick: (Article) -> Unit)
    : ListAdapter<Article, TrendingAdapter.VH>(ARTICLE_DIFF) {

    inner class VH(val b: ItemTrendingBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemTrendingBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, i: Int) {
        val a = getItem(i)
        h.b.tvRank.text   = "${i + 1}"
        h.b.tvTitle.text  = a.title ?: ""
        h.b.tvSource.text = a.sourceName?.uppercase() ?: ""
        h.b.tvTime.text   = TimeUtils.timeAgo(a.publishedAt)
        Glide.with(h.b.root).load(a.urlToImage).centerCrop()
            .placeholder(R.color.bg_card2).into(h.b.imgThumb)
        h.b.root.setOnClickListener { onClick(a) }
    }
}

// ── Article (generic list) ────────────────────────────────────
class ArticleAdapter(
    private val onClick: (Article) -> Unit,
    private val onSave:  (Article) -> Unit
) : ListAdapter<Article, ArticleAdapter.VH>(ARTICLE_DIFF) {

    inner class VH(val b: ItemArticleBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemArticleBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, i: Int) {
        val a = getItem(i)
        h.b.tvTitle.text  = a.title ?: ""
        h.b.tvDesc.text   = a.description ?: ""
        h.b.tvSource.text = a.sourceName?.uppercase() ?: ""
        h.b.tvTime.text   = TimeUtils.timeAgo(a.publishedAt)
        Glide.with(h.b.root).load(a.urlToImage).centerCrop()
            .placeholder(R.color.bg_card2).into(h.b.imgThumb)
        h.b.btnSave.setImageResource(
            if (a.isSaved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark_outline)
        h.b.btnSave.setColorFilter(h.b.root.context.getColor(
            if (a.isSaved) R.color.gold else R.color.text_hint))
        h.b.root.setOnClickListener { onClick(a) }
        h.b.btnSave.setOnClickListener { onSave(a) }
    }
}

// ── Category Chip ─────────────────────────────────────────────
class CategoryAdapter(
    private val items: List<Category>,
    private val onClick: (Category) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.VH>() {

    private var selectedId = items.firstOrNull()?.id

    inner class VH(val b: ItemCategoryChipBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemCategoryChipBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val c = items[i]; val sel = c.id == selectedId
        h.b.tvEmoji.text = c.emoji
        h.b.tvName.text  = c.name
        h.b.root.setCardBackgroundColor(h.b.root.context.getColor(
            if (sel) R.color.red else R.color.bg_card))
        h.b.tvName.setTextColor(h.b.root.context.getColor(
            if (sel) R.color.white else R.color.text_secondary))
        h.b.root.setOnClickListener {
            val prev = selectedId; selectedId = c.id
            notifyItemChanged(items.indexOfFirst { it.id == prev })
            notifyItemChanged(i); onClick(c)
        }
    }
}


class HistoryAdapter(private val onClick: (String) -> Unit)
    : RecyclerView.Adapter<HistoryAdapter.VH>() {

    private val list = mutableListOf<String>()
    fun submit(items: List<String>) { list.clear(); list.addAll(items); notifyDataSetChanged() }

    inner class VH(val b: ItemHistoryBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemHistoryBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun getItemCount() = list.size
    override fun onBindViewHolder(h: VH, i: Int) {
        h.b.tvQuery.text = list[i]; h.b.root.setOnClickListener { onClick(list[i]) }
    }
}
