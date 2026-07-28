package com.example.frisbeetraining.data.sync

import android.content.Context
import android.content.SharedPreferences

class SyncPrefs(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("frisbee_sync_prefs", Context.MODE_PRIVATE)

    fun getLastSyncTimestamp(): String {
        // Defaults to 1970. This ensures that on the very first install,
        // the app asks the server for absolutely everything.
        return prefs.getString("LAST_SYNC_TIME", "1970-01-01T00:00:00.000Z") ?: "1970-01-01T00:00:00.000Z"
    }

    fun updateLastSyncTimestamp(timestamp: String) {
        prefs.edit().putString("LAST_SYNC_TIME", timestamp).apply()
    }
}