package com.instantnews.newapp.ui.onboarding

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import com.instantnews.newapp.LoginScreen
import com.instantnews.newapp.MainActivity
import com.instantnews.newapp.R
import com.instantnews.newapp.databinding.ActivityOnboardingBinding
import com.instantnews.newapp.utils.Prefs
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private data class Page(val emoji: String, val title: String, val desc: String)

@AndroidEntryPoint
class OnboardingActivity : AppCompatActivity() {
    @Inject lateinit var prefs: Prefs

    private val pages = listOf(
        Page("⚡","Stay Ahead of the News","Breaking news, AI briefings & trending stories — all in one place."),
        Page("🌍","Your News, Your Way","Browse by country, save offline, share instantly.")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val b = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.viewPager.adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun onCreateViewHolder(p: ViewGroup, t: Int): RecyclerView.ViewHolder {
                val v = LayoutInflater.from(p.context).inflate(R.layout.item_onboarding, p, false)
                return object : RecyclerView.ViewHolder(v) {

                }
            }
            override fun getItemCount() = pages.size
            override fun onBindViewHolder(h: RecyclerView.ViewHolder, i: Int) {
                h.itemView.findViewById<TextView>(R.id.tvEmoji).text = pages[i].emoji
                h.itemView.findViewById<TextView>(R.id.tvTitle).text = pages[i].title
                h.itemView.findViewById<TextView>(R.id.tvDesc).text  = pages[i].desc
            }
        }

        TabLayoutMediator(b.dots, b.viewPager) { _, _ -> }.attach()

        b.btnNext.setOnClickListener {
            val cur = b.viewPager.currentItem
            if (cur < pages.lastIndex) b.viewPager.currentItem = cur + 1
            else {
                prefs.onboardingDone = true
                startActivity(Intent(this, LoginScreen::class.java))
                finish()
            }
        }

        b.btnSkip.setOnClickListener {
            prefs.onboardingDone = true
            startActivity(Intent(this, LoginScreen::class.java))
            finish()
        }
        b.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(pos: Int) {
                b.btnNext.text = if (pos == pages.lastIndex) "Get Started" else "Next"
                b.btnSkip.visibility = if (pos == pages.lastIndex) View.GONE else View.VISIBLE
            }
        })
    }
}
