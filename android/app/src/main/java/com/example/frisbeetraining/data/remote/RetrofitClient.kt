package com.example.frisbeetraining.data.remote

import android.content.Context
import com.google.gson.GsonBuilder
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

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

            // FIX: Force strict ISO-8601 formatting for all Dates so Node.js can parse them!
            val gson = GsonBuilder()
                .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
                .create()

            retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()
            currentIp = ipInput
        }

        return retrofit!!.create(SyncApiService::class.java)
    }
}