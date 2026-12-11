package com.ariakas.intervalssync.storage

import android.content.Context
import com.ariakas.intervalssync.model.ExportFormat
import com.ariakas.intervalssync.model.Keys
import com.ariakas.intervalssync.model.SyncOptions

class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("intervals_sync_prefs", Context.MODE_PRIVATE)

    fun loadKeys(): Keys {
        return Keys(
            intervals = sp.getString("intervals", "") ?: "",
            runalyze = sp.getString("runalyze", "") ?: "",
            clientId = sp.getString("clientId", "") ?: "",
            clientSecret = sp.getString("clientSecret", "") ?: "",
            refreshToken = sp.getString("refreshToken", "") ?: "",
            days = sp.getInt("days", 14).coerceIn(1, 3650),
            garminToken = sp.getString("garminToken", "") ?: ""
        )
    }

    fun saveKeys(keys: Keys) {
        sp.edit()
            .putString("intervals", keys.intervals)
            .putString("runalyze", keys.runalyze)
            .putString("clientId", keys.clientId)
            .putString("clientSecret", keys.clientSecret)
            .putString("refreshToken", keys.refreshToken)
            .putInt("days", keys.days.coerceIn(1, 3650))
            .putString("garminToken", keys.garminToken)
            .apply()
    }

    fun loadOptions(): SyncOptions {
        return SyncOptions(
            strava = sp.getBoolean("useStrava", true),
            runalyzeActivities = sp.getBoolean("useRunalyzeActivities", true),
            runalyzeHealth = sp.getBoolean("useRunalyzeHealth", true),
            garmin = sp.getBoolean("useGarmin", false),
            drive = sp.getBoolean("useDrive", false),
            driveUri = sp.getString("driveUri", "") ?: "",
            stravaFormat = ExportFormat.fromName(sp.getString("stravaFormat", ExportFormat.ORIGINAL_FIT.name)),
            runalyzeFormat = ExportFormat.fromName(sp.getString("runalyzeFormat", ExportFormat.ORIGINAL_FIT.name)),
            garminFormat = ExportFormat.fromName(sp.getString("garminFormat", ExportFormat.ORIGINAL_FIT.name)),
            driveFormat = ExportFormat.fromName(sp.getString("driveFormat", ExportFormat.ORIGINAL_FIT.name))
        )
    }

    fun saveOptions(options: SyncOptions) {
        sp.edit()
            .putBoolean("useStrava", options.strava)
            .putBoolean("useRunalyzeActivities", options.runalyzeActivities)
            .putBoolean("useRunalyzeHealth", options.runalyzeHealth)
            .putBoolean("useGarmin", options.garmin)
            .putBoolean("useDrive", options.drive)
            .putString("driveUri", options.driveUri)
            .putString("stravaFormat", options.stravaFormat.name)
            .putString("runalyzeFormat", options.runalyzeFormat.name)
            .putString("garminFormat", options.garminFormat.name)
            .putString("driveFormat", options.driveFormat.name)
            .apply()
    }

    fun summary(): String {
        return sp.getString("lastSummary", "Sin sincronizaciones recientes") ?: "Sin sincronizaciones recientes"
    }

    fun saveSummary(text: String) {
        sp.edit().putString("lastSummary", text).apply()
    }
}
