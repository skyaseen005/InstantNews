package com.instantnews.newapp.di

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.instantnews.newapp.BuildConfig
import com.instantnews.newapp.data.api.GroqApiService
import com.instantnews.newapp.data.api.NewsApiService
import com.instantnews.newapp.data.db.ArticleDao
import com.instantnews.newapp.data.db.NewsDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.Interceptor
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.OkHttpClient

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideOkHttp(): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()


    @Provides @Singleton
    fun provideNewsApi(client: OkHttpClient): NewsApiService =
        Retrofit.Builder()
            .baseUrl(BuildConfig.NEWS_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NewsApiService::class.java)


    @Provides
    @Singleton
    fun provideGroqApi(): GroqApiService {

        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("Authorization", "Bearer ${BuildConfig.GROQ_API_KEY}")

                    .addHeader("Content-Type", "application/json")
                    .build()
                chain.proceed(request)
            }
            .build()
        Log.d("API_KEY", BuildConfig.GROQ_API_KEY)

        return Retrofit.Builder()
            .baseUrl("https://api.groq.com/openai/v1/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GroqApiService::class.java)
    }


    @Provides @Singleton
    fun provideDb(@ApplicationContext ctx: Context): NewsDatabase =
        Room.databaseBuilder(ctx, NewsDatabase::class.java, "instant_news.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides @Singleton
    fun provideDao(db: NewsDatabase): ArticleDao = db.articleDao()
}
