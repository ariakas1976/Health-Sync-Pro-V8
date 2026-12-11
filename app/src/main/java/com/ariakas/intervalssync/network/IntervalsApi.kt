package com.ariakas.intervalssync.network

import android.util.Base64
import com.ariakas.intervalssync.model.ExportFormat
import com.ariakas.intervalssync.model.HttpFailure
import org.json.JSONArray
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.util.zip.GZIPInputStream

class IntervalsApi(private val apiKey: String) {

    data class ActivityItem(
        val id: String,
        val name: String
    )

    fun test() {
        val url = "https://intervals.icu/api/v1/athlete/0"
        val body = requestBytes("GET", url, null)
        if (body.isEmpty()) {
            throw HttpFailure(
                service = "intervals",
                endpoint = url,
                code = 200,
                response = "Respuesta vacía de Intervals.icu",
                sentPayload = null
            )
        }
    }

    fun activities(start: LocalDate, end: LocalDate): List<ActivityItem> {
        val url = "https://intervals.icu/api/v1/athlete/0/activities?oldest=$start&newest=$end"
        val jsonText = requestBytes("GET", url, null).toString(Charsets.UTF_8)
        val array = JSONArray(jsonText)
        val result = ArrayList<ActivityItem>(array.length())

        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = obj.optString("name").ifBlank {
                obj.optString("type").ifBlank { "Actividad $id" }
            }
            result.add(ActivityItem(id = id, name = name))
        }
        return result
    }

    fun wellness(start: LocalDate, end: LocalDate): JSONArray {
        val url = "https://intervals.icu/api/v1/athlete/0/wellness?oldest=$start&newest=$end"
        val jsonText = requestBytes("GET", url, null).toString(Charsets.UTF_8)
        return JSONArray(jsonText)
    }

    fun activityFile(activityId: String, format: ExportFormat = ExportFormat.ORIGINAL_FIT): ByteArray {
        val url = when (format) {
            ExportFormat.PROCESSED_FIT -> "https://intervals.icu/api/v1/activity/$activityId/fit-file"
            ExportFormat.ORIGINAL_FIT,
            ExportFormat.GPX,
            ExportFormat.TCX -> "https://intervals.icu/api/v1/activity/$activityId/file"
        }
        val raw = requestBytes("GET", url, null)
        return gunzipIfNeeded(raw)
    }

    private fun requestBytes(method: String, urlStr: String, payload: String?): ByteArray {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20_000
            readTimeout = 30_000
            val auth = Base64.encodeToString("API_KEY:$apiKey".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            setRequestProperty("Authorization", "Basic $auth")
            setRequestProperty("Accept", "*/*")
            if (payload != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }

        try {
            if (payload != null) {
                conn.outputStream.use { os ->
                    os.write(payload.toByteArray(Charsets.UTF_8))
                }
            }

            val code = conn.responseCode
            val stream: InputStream? = if (code in 200..299) conn.inputStream else conn.errorStream
            val bytes = stream?.use { it.readBytes() } ?: ByteArray(0)

            if (code !in 200..299) {
                throw HttpFailure(
                    service = "intervals",
                    endpoint = urlStr,
                    code = code,
                    response = bytes.toString(Charsets.UTF_8),
                    sentPayload = payload
                )
            }
            return bytes
        } finally {
            conn.disconnect()
        }
    }

    private fun gunzipIfNeeded(bytes: ByteArray): ByteArray {
        if (bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()) {
            GZIPInputStream(ByteArrayInputStream(bytes)).use { gzip ->
                return gzip.readBytes()
            }
        }
        return bytes
    }
}