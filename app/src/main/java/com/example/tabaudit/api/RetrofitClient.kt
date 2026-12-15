package com.example.tabaudit.api

import android.content.Context
import com.example.tabaudit.SessionManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {

    private var retrofit: Retrofit? = null
    private var currentBaseUrl: String? = null
    private var tunnelBaseUrl: String? = null

    @Synchronized
    fun updateBaseUrl(newUrl: String?) {
        if (newUrl.isNullOrBlank()) {
            tunnelBaseUrl = null
            return
        }
        val formatted = if (newUrl.endsWith("/")) newUrl else "$newUrl/"
        if (formatted != tunnelBaseUrl) {
            tunnelBaseUrl = formatted
            retrofit = null
            currentBaseUrl = null
        }
    }

    // Helper to build the client with the AuthInterceptor
    private fun buildClient(context: Context): OkHttpClient {
        val logging = HttpLoggingInterceptor()
        logging.setLevel(HttpLoggingInterceptor.Level.BODY)

        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .addInterceptor(AuthInterceptor(context))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Synchronized
    fun getApi(context: Context): TabApiService {
        // 1. Prefer live tunnel URL (from memory or cache)
        val activeTunnelUrl = tunnelBaseUrl ?: ServerUrlManager.getCachedUrl(context)

        // 2. Fall back to local LAN IP + Port from SessionManager if no tunnel URL exists
        val newUrl = if (!activeTunnelUrl.isNullOrBlank()) {
            if (activeTunnelUrl.endsWith("/")) activeTunnelUrl else "$activeTunnelUrl/"
        } else {
            val ip = SessionManager.getServerIp(context)
            val port = SessionManager.getServerPort(context)
            "http://$ip:$port/"
        }

        // Rebuild Retrofit if URL changes OR if it's null
        if (retrofit == null || newUrl != currentBaseUrl) {
            retrofit = Retrofit.Builder()
                .baseUrl(newUrl)
                .client(buildClient(context))
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            currentBaseUrl = newUrl
        }

        return retrofit!!.create(TabApiService::class.java)
    }
}