package com.instantnews.newapp.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.instantnews.newapp.CountryActivity
import com.instantnews.newapp.LoginScreen
import com.instantnews.newapp.MainActivity
import com.instantnews.newapp.TopicActivity
import com.instantnews.newapp.databinding.ActivitySplashBinding
import com.instantnews.newapp.ui.onboarding.OnboardingActivity
import com.instantnews.newapp.utils.Prefs
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@SuppressLint("CustomSplashScreen")
@AndroidEntryPoint
class SplashActivity : AppCompatActivity() {

    @Inject lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val b = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(b.root)

        lifecycleScope.launch {
            delay(1800)

            val nextScreen = when {
                !prefs.onboardingDone -> OnboardingActivity::class.java
                !prefs.isLoggedIn -> LoginScreen::class.java
                prefs.country.isEmpty() -> CountryActivity::class.java
                !prefs.topicsSelected -> TopicActivity::class.java
                else -> MainActivity::class.java
            }

            startActivity(Intent(this@SplashActivity, nextScreen))
            finish()
        }
    }
}