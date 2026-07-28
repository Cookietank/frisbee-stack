package com.example.frisbeetraining.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // TODO: Replace with your actual PC Tailscale IPv4 Address!
    // Make sure to keep the http:// and the :3000/ at the end.
    private const val TAILSCALE_IP = "http://100.69.195.80:3000/"

    val api: SyncApiService by lazy {
        Retrofit.Builder()
            .baseUrl(TAILSCALE_IP)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SyncApiService::class.java)
    }
}