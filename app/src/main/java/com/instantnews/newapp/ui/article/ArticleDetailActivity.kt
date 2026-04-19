package com.instantnews.newapp.ui.article

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.instantnews.newapp.R
import com.instantnews.newapp.data.model.Article
import com.instantnews.newapp.data.model.UiState
import com.instantnews.newapp.databinding.ActivityArticleDetailBinding
import com.instantnews.newapp.databinding.BottomSheetBiasBinding
import com.instantnews.newapp.databinding.BottomSheetOptionsBinding
import com.instantnews.newapp.databinding.BottomSheetReportBinding
import com.instantnews.newapp.utils.TimeUtils
import com.instantnews.newapp.viewmodel.AiFeaturesViewModel
import com.instantnews.newapp.viewmodel.ArticleViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ArticleDetailActivity : AppCompatActivity() {

    private lateinit var b: ActivityArticleDetailBinding
    private val vm: ArticleViewModel by viewModels()
    private val aiVm: AiFeaturesViewModel by viewModels()
    private lateinit var article: Article

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityArticleDetailBinding.inflate(layoutInflater)
        setContentView(b.root)

        @Suppress("DEPRECATION")
        article = intent.getParcelableExtra("article") ?: run { finish(); return }

        setSupportActionBar(b.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = ""
        b.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        bind()
        observe()
        vm.watchSaved(article.url)
    }

    private fun bind() {
        Glide.with(this).load(article.urlToImage).centerCrop()
            .placeholder(R.color.bg_card2).into(b.imgHero)

        b.tvCategoryBadge.text = (article.category ?: "NEWS").uppercase()
        b.tvSource.text        = article.sourceName ?: "Unknown"
        b.tvTitle.text         = article.title ?: ""
        b.tvAuthor.text        = article.author?.let { "By $it" } ?: "Staff Reporter"
        b.tvDate.text          = TimeUtils.formatDate(article.publishedAt)

        b.tvDescription.text   = article.description ?: ""
        val cleaned = article.content?.replace(Regex("\\[\\+\\d+ chars\\]"), "")?.trim() ?: ""
        b.tvContent.text       = cleaned
        b.tvContent.visibility = if (cleaned.isNotEmpty()) View.VISIBLE else View.GONE

        b.btnReadFull.setOnClickListener {
            CustomTabsIntent.Builder().setShowTitle(true).build()
                .launchUrl(this, article.url.toUri())
        }
        b.btnSave.setOnClickListener   { vm.toggleSave(article) }
        b.btnShare.setOnClickListener  { share() }
        b.btnMore.setOnClickListener   { showOptions() }
        b.btnReport.setOnClickListener { showReport() }
        b.btnAiSummary.setOnClickListener { vm.getSummary(article) }

        b.btnBiasDetector.setOnClickListener { showBiasSheet() }
        b.btnDebate.setOnClickListener      { showDebateSheet() }
        b.btnAskNews.setOnClickListener     {
            startActivity(Intent(this, ArticleChatActivity::class.java).putExtra("article", article))
        }
    }

    private fun observe() {
        lifecycleScope.launch {
            vm.saved.collectLatest { saved ->
                b.btnSave.setImageResource(if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark_outline)
                b.btnSave.setColorFilter(getColor(if (saved) R.color.gold else R.color.text_primary))
            }
        }
        lifecycleScope.launch {
            vm.summary.collectLatest { state ->
                when (state) {
                    is UiState.Loading -> {
                        b.tvAiIdle.visibility      = View.GONE
                        b.progressAi.visibility    = View.VISIBLE
                        b.tvAiSummary.visibility   = View.GONE
                        b.btnAiSummary.isEnabled   = false
                    }
                    is UiState.Success -> {
                        b.tvAiIdle.visibility      = View.GONE
                        b.progressAi.visibility    = View.GONE
                        b.tvAiSummary.visibility   = View.VISIBLE
                        b.tvAiSummary.text         = state.data
                        b.btnAiSummary.text        = "Regenerate"
                        b.btnAiSummary.isEnabled   = true
                    }
                    is UiState.Error -> {
                        b.tvAiIdle.visibility      = View.GONE
                        b.progressAi.visibility    = View.GONE
                        b.tvAiSummary.visibility   = View.VISIBLE
                        b.tvAiSummary.text         = "⚠️ ${state.message}"
                        b.btnAiSummary.isEnabled   = true
                    }
                    else -> {
                        b.tvAiIdle.visibility      = View.VISIBLE
                        b.progressAi.visibility    = View.GONE
                        b.tvAiSummary.visibility   = View.GONE
                    }
                }
            }
        }
        lifecycleScope.launch {
            vm.reported.collectLatest { if (it) Toast.makeText(this@ArticleDetailActivity, "✅ Reported. Thank you!", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun share() {
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${article.title}\n\n${article.url}\n\nShared via Instant News")
        }, "Share Article"))
    }

    private fun showOptions() {
        val d = BottomSheetDialog(this, R.style.BottomSheetTheme)
        val b2 = BottomSheetOptionsBinding.inflate(layoutInflater)
        d.setContentView(b2.root)
        b2.optSave.setOnClickListener    { vm.toggleSave(article); d.dismiss() }
        b2.optShare.setOnClickListener   { share(); d.dismiss() }
        b2.optBrowser.setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, article.url.toUri())); d.dismiss() }
        b2.optReport.setOnClickListener  { showReport(); d.dismiss() }
        d.show()
    }

    private fun showReport() {
        val d = BottomSheetDialog(this, R.style.BottomSheetTheme)
        val b2 = BottomSheetReportBinding.inflate(layoutInflater)
        d.setContentView(b2.root)
        listOf(b2.r1, b2.r2, b2.r3, b2.r4).forEach { it.setOnClickListener { vm.report(); d.dismiss() } }
        d.show()
    }
    private fun showBiasSheet() {
        val d = BottomSheetDialog(this, R.style.BottomSheetTheme)
        val bv = BottomSheetBiasBinding.inflate(layoutInflater)
        d.setContentView(bv.root)
        bv.layoutBiasLoading.visibility = View.VISIBLE
        d.show()

        lifecycleScope.launch {
            aiVm.detectBias(article)
            aiVm.bias.collectLatest { state ->
                when (state) {
                    is UiState.Success -> {
                        bv.layoutBiasLoading.visibility = View.GONE
                        val r = state.data
                        // score is -100 to 100, map to 0-200
                        bv.biasMeter.progress    = r.score + 100
                        bv.tvBiasLabel.text      = r.label
                        bv.tvBiasExplanation.text = r.explanation
                        bv.emotionMeter.progress = r.emotionalScore
                    }
                    is UiState.Error -> { bv.layoutBiasLoading.visibility = View.GONE }
                    else -> {}
                }
            }
        }
    }

    private fun showDebateSheet() {
        // Launch DebateActivity or show BottomSheet
        startActivity(Intent(this, ArticleChatActivity::class.java)
            .putExtra("article", article)
            .putExtra("mode", "debate"))
    }
}
