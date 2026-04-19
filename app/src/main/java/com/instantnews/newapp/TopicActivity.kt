package com.instantnews.newapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.instantnews.newapp.databinding.ActivityTopicBinding
import com.instantnews.newapp.ui.home.HomeFragment
import com.instantnews.newapp.R
import com.instantnews.newapp.utils.Prefs
import javax.inject.Inject
import dagger.hilt.android.AndroidEntryPoint
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore


data class Topic(
    val name: String,
    val emoji: String,
    val cardColor: String,
    val accentColor: String,
    var isSelected: Boolean = false
)
@AndroidEntryPoint
class TopicActivity : AppCompatActivity() {
    @Inject
    lateinit var prefs: Prefs
    private val db = FirebaseFirestore.getInstance()
    private val user = FirebaseAuth.getInstance().currentUser
    private lateinit var binding: ActivityTopicBinding
    private lateinit var topicAdapter: TopicAdapter


    private val topics = mutableListOf(
        Topic("Entertainment", "🎬", "#1A1A3A", "#8B2FC9"),
        Topic("Science", "🔬", "#0D2137", "#1A8FE3"),
        Topic("Sports", "⚽", "#0D2A1A", "#1DB954"),
        Topic("Business", "📈", "#1A2A0D", "#5A9E2F"),
        Topic("Technology", "💻", "#1A1A2E", "#4361EE"),
        Topic("Health", "❤️", "#2A0D1A", "#E84393"),
        Topic("Politics", "🏛️", "#2A1A0D", "#D4702A"),
        Topic("Travel", "✈️", "#0D1A2A", "#0ABDE3"),

        // 🔥 New ones
        Topic("Education", "🎓", "#1A1F2E", "#3A86FF"),
        Topic("Environment", "🌱", "#0D2E1A", "#2ECC71"),
        Topic("World", "🌍", "#0D1F2E", "#00A8E8"),
        Topic("Food", "🍔", "#2E1A0D", "#FF9F43"),
        Topic("Lifestyle", "🧘", "#2A1A2A", "#9B59B6")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTopicBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get country name passed from previous screen
        val countryName = intent.getStringExtra("country_name") ?: "Global"

        setupHeader(countryName)
        setupRecyclerView()
        setupContinueButton()
    }


    private fun setupHeader(countryName: String) {
        binding.tvCountryPill.text = "🌍  $countryName"
        updateSelectionCount()
    }


    private fun setupRecyclerView() {
        topicAdapter = TopicAdapter(topics) { position ->
            onTopicToggled(position)
        }

        binding.rvTopics.apply {
            layoutManager = GridLayoutManager(this@TopicActivity, 2)
            adapter = topicAdapter
            setHasFixedSize(true)
        }
    }

    private fun onTopicToggled(position: Int) {
        topics[position].isSelected = !topics[position].isSelected
        topicAdapter.notifyItemChanged(position)
        updateSelectionCount()
    }

    private fun updateSelectionCount() {
        val count = topics.count { it.isSelected }
        binding.tvSelectionCount.text = when (count) {
            0 -> "Select at least 1 topic"
            1 -> "1 topic selected"
            else -> "$count topics selected"
        }
        // Highlight text when something is selected
        val color = if (count > 0) "#D4924A" else "#AA9E8A"
        binding.tvSelectionCount.setTextColor(Color.parseColor(color))
    }


    private fun setupContinueButton() {
        binding.btnContinue.setOnClickListener {
            val selectedTopics = topics.filter { it.isSelected }.map { it.name }

            if (selectedTopics.isEmpty()) {
                Toast.makeText(this, "Please select at least one topic!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            navigateToHome(selectedTopics)
        }
    }

    private fun navigateToHome(selectedTopics: List<String>) {

        prefs.topicsSelected = true

        val country = intent.getStringExtra("country_name") ?: ""

        user?.uid?.let { uid ->
            db.collection("users").document(uid)
                .set(
                    mapOf(
                        "country" to country,
                        "topics" to selectedTopics
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                )
        }

        val homeIntent = Intent(this, MainActivity::class.java)
        homeIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(homeIntent)

        finish()
    }

    class TopicAdapter(
        private val topics: List<Topic>,
        private val onTopicClick: (Int) -> Unit
    ) : RecyclerView.Adapter<TopicAdapter.TopicViewHolder>() {

        inner class TopicViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val card: CardView = itemView.findViewById(R.id.topicCard)
            val overlay: View = itemView.findViewById(R.id.cardOverlay)
            val emoji: TextView = itemView.findViewById(R.id.tvTopicEmoji)
            val name: TextView = itemView.findViewById(R.id.tvTopicName)
            val selectedOverlay: View = itemView.findViewById(R.id.selectedOverlay)
            val checkmark: TextView = itemView.findViewById(R.id.tvCheck)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TopicViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_topic, parent, false)
            return TopicViewHolder(view)
        }

        override fun onBindViewHolder(holder: TopicViewHolder, position: Int) {
            val topic = topics[position]

            holder.card.setCardBackgroundColor(Color.parseColor(topic.cardColor))

            holder.emoji.text = topic.emoji
            holder.name.text = topic.name
            if (topic.isSelected) {
                holder.selectedOverlay.visibility = View.VISIBLE
                holder.checkmark.visibility = View.VISIBLE

                holder.selectedOverlay.setBackgroundColor(
                    Color.parseColor(topic.accentColor + "55")
                )
                holder.card.cardElevation = 16f

                holder.card.animate().scaleX(0.96f).scaleY(0.96f).setDuration(120).start()
            } else {
                holder.selectedOverlay.visibility = View.GONE
                holder.checkmark.visibility = View.GONE
                holder.card.cardElevation = 6f
                holder.card.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
            }

            holder.card.setOnClickListener {
                onTopicClick(position)
            }
        }

        override fun getItemCount() = topics.size
    }
}