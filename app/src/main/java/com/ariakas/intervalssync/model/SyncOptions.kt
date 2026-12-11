package com.ariakas.intervalssync.model

enum class ExportFormat(val label: String, val extension: String) {
    ORIGINAL_FIT("FIT original", "fit"),
    PROCESSED_FIT("FIT procesado Intervals", "fit"),
    GPX("GPX", "gpx"),
    TCX("TCX", "tcx");

    companion object {
        fun fromName(value: String?): ExportFormat {
            return entries.firstOrNull { it.name == value } ?: ORIGINAL_FIT
        }
    }
}

data class SyncOptions(
    val strava: Boolean = true,
    val runalyzeActivities: Boolean = true,
    val runalyzeHealth: Boolean = true,
    val garmin: Boolean = false,
    val drive: Boolean = false,
    val driveUri: String = "",
    val stravaFormat: ExportFormat = ExportFormat.ORIGINAL_FIT,
    val runalyzeFormat: ExportFormat = ExportFormat.ORIGINAL_FIT,
    val garminFormat: ExportFormat = ExportFormat.ORIGINAL_FIT,
    val driveFormat: ExportFormat = ExportFormat.ORIGINAL_FIT
)
```[cite: 14]

