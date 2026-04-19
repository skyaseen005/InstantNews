package com.instantnews.newapp.utils

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

object TimeUtils {
    private val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    private val display = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    fun timeAgo(publishedAt: String?): String {
        if (publishedAt.isNullOrBlank()) return ""
        return try {
            val d    = iso.parse(publishedAt) ?: return ""
            val diff = System.currentTimeMillis() - d.time
            val min  = diff / 60_000; val hr = diff / 3_600_000; val day = diff / 86_400_000
            when { min < 1 -> "Just now"; min < 60 -> "${min}m ago"
                   hr < 24 -> "${hr}h ago"; day < 7 -> "${day}d ago"
                   else    -> display.format(d) }
        } catch (e: Exception) { publishedAt.take(10) }
    }

    fun formatDate(publishedAt: String?): String {
        if (publishedAt.isNullOrBlank()) return ""
        return try { display.format(iso.parse(publishedAt) ?: return "") }
        catch (e: Exception) { publishedAt.take(10) }
    }

    fun todayString(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
}

@Singleton
class Prefs @Inject constructor(@ApplicationContext ctx: Context) {

    private val p = ctx.getSharedPreferences("in_prefs", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = p.getBoolean("ob_done", false)
        set(value) = p.edit().putBoolean("ob_done", value).apply().let {}

    var lastBriefDate: String
        get() = p.getString("last_brief", "") ?: ""
        set(value) = p.edit().putString("last_brief", value).apply().let {}

    var country: String
        get() = p.getString("country", "") ?: ""   // 🔥 change default "" (important)
        set(value) = p.edit().putString("country", value).apply().let {}

    // ✅ ADD THIS
    var isLoggedIn: Boolean
        get() = p.getBoolean("is_logged_in", false)
        set(value) = p.edit().putBoolean("is_logged_in", value).apply().let {}

    // ✅ ADD THIS
    var topicsSelected: Boolean
        get() = p.getBoolean("topics_selected", false)
        set(value) = p.edit().putBoolean("topics_selected", value).apply().let {}
}
