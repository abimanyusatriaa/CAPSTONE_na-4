package com.example.sikumbangmadu_kader.data.remote.api

import android.content.Context
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Properties
import java.util.concurrent.TimeUnit

object ApiClient {

    /**
     * BASE_URL dimuat dari file konfigurasi environment `assets/env.properties`
     * (tidak ditulis statis di source code Kotlin).
     */
    var BASE_URL: String = ""
        private set

    fun init(context: Context) {
        if (BASE_URL.isNotBlank()) return
        try {
            val props = Properties()
            context.assets.open("env.properties").use { props.load(it) }
            val configured = props.getProperty("API_BASE_URL")?.trim().orEmpty()
            if (configured.isNotBlank()) {
                BASE_URL = if (configured.endsWith("/")) configured else "$configured/"
            }
        } catch (_: Exception) {
            // Abaikan jika file tidak ditemukan saat preview IDE
        }
    }

    // Token Sanctum yang tersimpan setelah login
    var authToken: String? = null

    private val loggingInterceptor by lazy {
        HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS
        }
    }

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val requestBuilder = chain.request().newBuilder()
                    .addHeader("Accept", "application/json")
                authToken?.let { token ->
                    requestBuilder.addHeader("Authorization", "Bearer $token")
                }
                chain.proceed(requestBuilder.build())
            }
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val gson by lazy {
        GsonBuilder()
            .setLenient()
            .create()
    }

    private val retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    val apiService: ApiService by lazy {
        retrofit.create(ApiService::class.java)
    }
}
