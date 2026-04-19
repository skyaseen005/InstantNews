package com.instantnews.newapp.data.api

import com.instantnews.newapp.data.model.ApiNewsResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface NewsApiService {

    @GET("top-headlines")
    suspend fun getTopHeadlines(
        @Query("country")  country:  String  = "us",
        @Query("category") category: String? = null,
        @Query("pageSize") pageSize: Int     = 20,
        @Query("page")     page:     Int     = 1,
        @Query("apiKey")   apiKey:   String
    ): Response<ApiNewsResponse>

    @GET("everything")
    suspend fun searchArticles(
        @Query("q")        query:    String,
        @Query("language") language: String  = "en",
        @Query("sortBy")   sortBy:   String  = "relevancy",
        @Query("from")     from:     String? = null,
        @Query("pageSize") pageSize: Int     = 20,
        @Query("page")     page:     Int     = 1,
        @Query("apiKey")   apiKey:   String
    ): Response<ApiNewsResponse>

    @GET("everything")
    suspend fun getTrending(
        @Query("q")        query:    String  = "world OR technology OR science OR business",
        @Query("sortBy")   sortBy:   String  = "popularity",
        @Query("language") language: String  = "en",
        @Query("pageSize") pageSize: Int     = 20,
        @Query("apiKey")   apiKey:   String
    ): Response<ApiNewsResponse>
}
