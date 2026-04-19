package com.instantnews.newapp

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.instantnews.newapp.databinding.ItemProfileTopicBadgeBinding

class ProfileTopicBadgeAdapter(
    private val topics: List<String>,
    private val colorMap: Map<String, String>,
    private val onClick: (String) -> Unit
) : RecyclerView.Adapter<ProfileTopicBadgeAdapter.VH>() {


    private val emojiMap = mapOf(
        "Entertainment" to "🎬", "Science"  to "🔬", "Sports"      to "⚽",
        "Business"      to "📈", "Technology" to "💻", "Health"     to "❤️",
        "Politics"      to "🏛️", "Travel"    to "✈️", "Education"  to "🎓",
        "Environment"   to "🌱", "World"     to "🌍", "Food"        to "🍔",
        "Lifestyle"     to "🧘"
    )

    inner class VH(val b: ItemProfileTopicBadgeBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemProfileTopicBadgeBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = topics.size

    override fun onBindViewHolder(h: VH, i: Int) {
        val topic = topics[i]
        val hex   = colorMap[topic] ?: "#4361EE"
        val color = Color.parseColor(hex)

        h.b.tvTopicEmoji.text = emojiMap[topic] ?: "📰"
        h.b.tvTopicName.text  = topic

        // tint background at 30% opacity
        h.b.root.setCardBackgroundColor(
            Color.argb(77, Color.red(color), Color.green(color), Color.blue(color))
        )
        // colored bottom bar accent
        h.b.accentBar.setBackgroundColor(color)

        h.b.root.setOnClickListener { onClick(topic) }
    }
}
