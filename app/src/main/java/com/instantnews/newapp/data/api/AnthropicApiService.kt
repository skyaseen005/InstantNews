package com.instantnews.newapp.data.api




import com.instantnews.newapp.data.model.GroqRequest
import com.instantnews.newapp.data.model.GroqResponse


import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

interface GroqApiService {

    @POST("responses")
    suspend fun createResponse(
        @Body request: GroqRequest
    ): Response<GroqResponse>
}