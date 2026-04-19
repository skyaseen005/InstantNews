package com.instantnews.newapp


import android.content.Intent
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.instantnews.newapp.ui.home.HomeFragment
import com.instantnews.newapp.ui.categories.CategoriesFragment
import com.instantnews.newapp.ui.saved.SavedFragment
import com.instantnews.newapp.R
import com.instantnews.newapp.ui.Profile.ProfileFragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        // Default fragment
        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
            bottomNav.selectedItemId = R.id.homeFragment
        }

        // Bottom navigation click handling
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.homeFragment -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.categoriesFragment -> {
                    loadFragment(CategoriesFragment())
                    true
                }
                R.id.savedFragment -> {
                    loadFragment(SavedFragment())
                    true
                }
                R.id.ProfileFragment->{
                    loadFragment(ProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: androidx.fragment.app.Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}