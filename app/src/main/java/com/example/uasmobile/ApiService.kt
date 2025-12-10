package com.example.uasmobile

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*


interface ApiService {
    // 1. GET ALL EVENTS
    @GET("api.php")
    suspend fun getAllEvents(): Response<EventListResponse>

    // 2. GET STATISTICS
    @GET("api.php")
    suspend fun getStatistics(@Query("stats") stats: Int = 1): Response<StatsResponse>

    // 3. CREATE EVENT
    @POST("api.php")
    suspend fun createEvent(@Body event: Event): Response<SingleEventResponse>

    // 4. UPDATE EVENT
    @PUT("api.php")
    suspend fun updateEvent(@Query("id") id: String, @Body event: Event): Response<SingleEventResponse>

    // 5. DELETE EVENT
    @DELETE("api.php")
    suspend fun deleteEvent(@Query("id") id: String): Response<SingleEventResponse>

    @GET("api.php")
    suspend fun getEventById(@Query("id") id: String): Response<SingleEventResponse>
}

object RetrofitClient {
    private const val BASE_URL = "http://104.248.153.158/event-api/"

    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}