package com.example.frisbeetraining.data.remote

import android.content.Context
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private var retrofit: Retrofit? = null
    private var currentIp: String? = null

    fun getApi(context: Context): SyncApiService {
        val prefs = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)
        val ipInput = prefs.getString("TAILSCALE_IP", "100.x.x.x:3000") ?: "100.x.x.x:3000"

        var baseUrl = ipInput
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            baseUrl = "http://$baseUrl"
        }
        if (!baseUrl.endsWith("/")) {
            baseUrl = "$baseUrl/"
        }

        if (retrofit == null || currentIp != ipInput) {
            val gson = GsonBuilder()
                .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
                .create()

            val okHttpClient = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()

            retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()

            currentIp = ipInput
        }

        return retrofit!!.create(SyncApiService::class.java)
    }

    // THE FIX: Allows the UI to forcefully dump the corrupted network cache!
    fun reset() {
        retrofit = null
        currentIp = null
    }
}