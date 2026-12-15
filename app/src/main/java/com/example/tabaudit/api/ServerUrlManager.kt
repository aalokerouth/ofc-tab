package com.example.tabaudit.api

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ServerUrlManager {
    private const val GIST_API_URL =
        "https://api.github.com/gists/ba2499a4163a69f1b140c47ded205e60"
    private const val PREFS_NAME = "server_url_prefs"
    private const val KEY_SAVED_URL = "live_base_url"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun getCachedUrl(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SAVED_URL, null)
    }

    fun fetchLiveUrl(context: Context, onComplete: (url: String?, isFresh: Boolean) -> Unit) {
        Thread {
            val request = Request.Builder()
                .url(GIST_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "TabAudit-Android")
                .build()

            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string() ?: ""
                        val gistJson = JSONObject(body)
                        val contentStr = gistJson
                            .getJSONObject("files")
                            .getJSONObject("server_url.json")
                            .getString("content")

                        var liveUrl = JSONObject(contentStr).getString("url").trim()
                        if (!liveUrl.endsWith("/")) liveUrl += "/"

                        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                            .edit()
                            .putString(KEY_SAVED_URL, liveUrl)
                            .apply()

                        RetrofitClient.updateBaseUrl(liveUrl)
                        onComplete(liveUrl, true)
                        return@Thread
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Fallback to cached tunnel URL if Gist fetch fails
            val cached = getCachedUrl(context)
            if (!cached.isNullOrBlank()) {
                RetrofitClient.updateBaseUrl(cached)
            }
            onComplete(cached, false)
        }.start()
    }
}