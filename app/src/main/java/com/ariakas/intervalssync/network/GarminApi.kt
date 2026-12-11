package com.ariakas.intervalssync.network

import com.ariakas.intervalssync.model.ExportFormat
import com.ariakas.intervalssync.model.HttpFailure

class GarminApi(private val accessToken: String) {

    fun test() {
        if (accessToken.isBlank()) {
            throw HttpFailure(
                service = "Garmin",
                endpoint = "oauth/token",
                code = 401,
                response = "Token de acceso de Garmin vacío"
            )
        }
    }

    fun uploadActivity(file: ByteArray, title: String, format: ExportFormat) {
        val boundary = "----IntervalsSync${System.currentTimeMillis()}"
        val body = Multipart.activity(
            boundary = boundary,
            file = file,
            title = title,
            includeDataType = false
        )
        // Revisa la URL exacta habilitada en tu cuenta de Garmin Connect Developer Program
        val endpoint = "https://apis.garmin.com/wellness-api/rest/activities"
        val headers = mapOf(
            "Authorization" to "Bearer $accessToken",
            "Accept" to "application/json"
        )
        val result = Http.call(
            service = "Garmin",
            url = endpoint,
            method = "POST",
            headers = headers,
            body = body,
            contentType = "multipart/form-data; boundary=$boundary"
        )
        Http.requireSuccess(
            service = "Garmin",
            endpoint = endpoint,
            result = result,
            payload = "${format.label} (${file.size} bytes)"
        )
    }
}
```[cite: 14, 17, 18]

Haz este **Paso 1** y dime cuando esté listo para pasar al **Paso 2**.
