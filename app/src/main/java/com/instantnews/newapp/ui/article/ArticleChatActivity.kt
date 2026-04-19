package com.instantnews.newapp.ui.article


import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.instantnews.newapp.adapter.ChatAdapter
import com.instantnews.newapp.data.model.Article
import com.instantnews.newapp.data.model.ChatMessage
import com.instantnews.newapp.databinding.ActivityArticleChatBinding
import com.instantnews.newapp.viewmodel.AiFeaturesViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ArticleChatActivity : AppCompatActivity() {

    private lateinit var b: ActivityArticleChatBinding
    private val vm: AiFeaturesViewModel by viewModels()
    private lateinit var article: Article
    private lateinit var adapter: ChatAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityArticleChatBinding.inflate(layoutInflater)
        setContentView(b.root)

        @Suppress("DEPRECATION")
        article = intent.getParcelableExtra("article") ?: run { finish(); return }

        b.tvArticleTitle.text = article.title
        b.toolbar.setNavigationOnClickListener { finish() }

        adapter = ChatAdapter()
        b.rvChat.adapter = adapter
        b.rvChat.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }

        // Seed with welcome message
        vm.clearChat()

        lifecycleScope.launch {
            vm.chat.collectLatest { messages ->
                adapter.submitList(messages)
                if (messages.isNotEmpty())
                    b.rvChat.smoothScrollToPosition(messages.size - 1)
            }
        }

        lifecycleScope.launch {
            vm.chatLoading.collectLatest { loading ->
                b.progressChat.visibility = if (loading) View.VISIBLE else View.GONE
                b.btnSend.isEnabled = !loading
            }
        }

        b.btnSend.setOnClickListener { sendMessage() }
        b.etMessage.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_SEND) { sendMessage(); true } else false
        }

        // Suggested questions
        val suggestions = listOf(
            "What is the main point?",
            "Who is affected by this?",
            "What happens next?",
            "Is this good or bad news?"
        )
        suggestions.forEach { q ->
            val chip = com.google.android.material.chip.Chip(this).apply {
                text = q
                isCheckable = false
                setChipBackgroundColorResource(com.instantnews.newapp.R.color.bg_chip)
                setTextColor(getColor(com.instantnews.newapp.R.color.text_secondary))
                setOnClickListener {
                    b.etMessage.setText(q)
                    sendMessage()
                }
            }
            b.chipSuggestions.addView(chip)
        }
    }

    private fun sendMessage() {
        val msg = b.etMessage.text.toString().trim()
        if (msg.isEmpty()) return
        b.etMessage.setText("")
        vm.sendChatMessage(article, msg)
    }
}