package com.instantnews.newapp.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.instantnews.newapp.data.model.UiState
import com.instantnews.newapp.data.repository.NewsRepository
import com.instantnews.newapp.utils.Prefs
import com.instantnews.newapp.utils.TimeUtils
import com.instantnews.newapp.R
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class DailyBriefWorker @AssistedInject constructor(
    @Assisted ctx: Context,
    @Assisted params: WorkerParameters,
    private val repo: NewsRepository,
    private val prefs: Prefs
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val today = TimeUtils.todayString()
        if (prefs.lastBriefDate == today) return Result.success()
        return try {
            var articles = emptyList<com.instantnews.newapp.data.model.Article>()
            repo.headlines(country = prefs.country).collect { s ->
                if (s is UiState.Success) articles = s.data
            }
            if (articles.isEmpty()) return Result.retry()
            val brief = repo.dailyBrief(articles).getOrNull() ?: return Result.retry()
            prefs.lastBriefDate = today
            notify(brief.headline)
            Result.success()
        } catch (e: Exception) { Result.retry() }
    }

    private fun notify(headline: String) {
        val mgr = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            mgr.createNotificationChannel(NotificationChannel("brief","Daily Brief", NotificationManager.IMPORTANCE_DEFAULT))
        mgr.notify(1001, NotificationCompat.Builder(applicationContext, "brief")
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle("Today's AI Brief")
            .setContentText(headline)
            .setAutoCancel(true).build())
    }
}
