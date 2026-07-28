package com.example.frisbeetraining.data.sync

import android.content.Context
import android.content.SharedPreferences

class SyncPrefs(context: Context) {
    // Expose the raw prefs so we can attach a live UI listener
    val prefs: SharedPreferences = context.getSharedPreferences("frisbee_settings", Context.MODE_PRIVATE)

    fun getLastSyncTimestamp(): String {
        return prefs.getString("LAST_SYNC_TIME", "1970-01-01T00:00:00.000Z") ?: "1970-01-01T00:00:00.000Z"
    }

    fun updateLastSyncTimestamp(timestamp: String) {
        prefs.edit().putString("LAST_SYNC_TIME", timestamp).apply()
    }
}