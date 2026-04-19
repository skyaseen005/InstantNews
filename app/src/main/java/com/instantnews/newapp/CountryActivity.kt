package com.instantnews.newapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.instantnews.newapp.adapter.CountryAdapter
import com.instantnews.newapp.data.model.Country
import com.instantnews.newapp.viewmodel.CountryViewModel
import com.instantnews.newapp.databinding.ActivityCountryBinding
import com.instantnews.newapp.utils.Prefs
import javax.inject.Inject
import dagger.hilt.android.AndroidEntryPoint
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@AndroidEntryPoint
class CountryActivity : AppCompatActivity() {
    @Inject lateinit var prefs: Prefs
    private val db = FirebaseFirestore.getInstance()
    private val user = FirebaseAuth.getInstance().currentUser
    private lateinit var binding: ActivityCountryBinding
    private val viewModel: CountryViewModel by viewModels()
    private lateinit var adapter: CountryAdapter
    private var fullList: List<Country> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Dark status bar to match theme
        window.statusBarColor = android.graphics.Color.parseColor("#0D0D12")

        binding = ActivityCountryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupAdapter()
        setupRecyclerView()
        observeViewModel()
        setupSearch()
    }

    private fun setupAdapter() {
        adapter = CountryAdapter(emptyList()) { selectedCountry ->
            // ✅ Same as your original: passes country_name to TopicActivity
            val selected = selectedCountry.name.common

// ✅ Save in Prefs
            prefs.country = selected

// ✅ Save in Firestore
            user?.uid?.let { uid ->
                db.collection("users").document(uid)
                    .set(mapOf("country" to selected), com.google.firebase.firestore.SetOptions.merge())
            }

// 👉 Move to Topics
            val intent = Intent(this, TopicActivity::class.java)
            intent.putExtra("country_name", selected)
            startActivity(intent)
        }
    }

    private fun setupRecyclerView() {
        binding.countryRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.countryRecyclerView.adapter = adapter
        // Smooth scroll & no over-scroll glow
        binding.countryRecyclerView.overScrollMode = android.view.View.OVER_SCROLL_NEVER
    }

    private fun observeViewModel() {
        viewModel.countryList.observe(this) { list ->
            fullList = list
            adapter.updateList(list)
        }

        viewModel.isLoading.observe(this) {
            // show/hide progress bar if needed
        }

        viewModel.errorMessage.observe(this) {
            // show toast if needed
        }
    }

    private fun setupSearch() {

        binding.searchBar.doOnTextChanged { text, _, _, _ ->
            val query = text.toString()

            val filtered = fullList.filter {
                it.name.common.contains(query, ignoreCase = true)
            }

            adapter.updateList(filtered)
        }
    }
}