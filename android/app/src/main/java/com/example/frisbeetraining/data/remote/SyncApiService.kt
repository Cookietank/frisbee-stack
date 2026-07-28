package com.example.frisbeetraining.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface SyncApiService {

    // PULL: Get everything modified since our last sync
    @GET("api/sync/pull")
    suspend fun pullData(@Query("lastSync") lastSyncIsoStr: String): Response<SyncPullResponse>

    // PUSH: Send our offline local changes to the server
    @POST("api/sync/push")
    suspend fun pushData(@Body payload: SyncPayload): Response<SyncPushResponse>
}