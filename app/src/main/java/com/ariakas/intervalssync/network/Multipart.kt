package com.ariakas.intervalssync.network

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

object Multipart {

    data class Field(val name: String, val value: String)
    data class FilePart(
        val fieldName: String,
        val fileName: String,
        val mimeType: String,
        val bytes: ByteArray
    )

    fun activity(
        boundary: String,
        file: ByteArray,
        title: String,
        includeDataType: Boolean = false,
        fileName: String = "activity.fit",
        mimeType: String = "application/octet-stream"
    ): ByteArray {
        val lineEnd = "\r\n"
        val twoHyphens = "--"
        val out = ByteArrayOutputStream()
        val dos = DataOutputStream(out)

        if (includeDataType) {
            dos.writeBytes(twoHyphens + boundary + lineEnd)
            dos.writeBytes("Content-Disposition: form-data; name=\"data_type\"$lineEnd$lineEnd")
            dos.writeBytes("fit$lineEnd")
        }

        if (title.isNotBlank()) {
            dos.writeBytes(twoHyphens + boundary + lineEnd)
            dos.writeBytes("Content-Disposition: form-data; name=\"name\"$lineEnd$lineEnd")
            dos.write(title.toByteArray(Charsets.UTF_8))
            dos.writeBytes(lineEnd)
        }

        dos.writeBytes(twoHyphens + boundary + lineEnd)
        dos.writeBytes(
            "Content-Disposition: form-data; name=\"file\"; filename=\"$fileName\"$lineEnd"
        )
        dos.writeBytes("Content-Type: $mimeType$lineEnd$lineEnd")
        dos.write(file)
        dos.writeBytes(lineEnd)

        dos.writeBytes(twoHyphens + boundary + twoHyphens + lineEnd)
        dos.flush()
        return out.toByteArray()
    }

    fun post(
        urlString: String,
        headers: Map<String, String> = emptyMap(),
        fields: List<Field> = emptyList(),
        file: FilePart,
        connectTimeoutMs: Int = 20_000,
        readTimeoutMs: Int = 30_000
    ): Pair<Int, String> {
        val boundary = "----IntervalsSyncBoundary${System.currentTimeMillis()}"
        val lineEnd = "\r\n"
        val twoHyphens = "--"

        val bodyOut = ByteArrayOutputStream()
        DataOutputStream(bodyOut).use { out ->
            for (field in fields) {
                out.writeBytes(twoHyphens + boundary + lineEnd)
                out.writeBytes("Content-Disposition: form-data; name=\"${field.name}\"$lineEnd")
                out.writeBytes("Content-Type: text/plain; charset=UTF-8$lineEnd")
                out.writeBytes(lineEnd)
                out.write(field.value.toByteArray(Charsets.UTF_8))
                out.writeBytes(lineEnd)
            }

            out.writeBytes(twoHyphens + boundary + lineEnd)
            out.writeBytes(
                "Content-Disposition: form-data; name=\"${file.fieldName}\"; filename=\"${file.fileName}\"$lineEnd"
            )
            out.writeBytes("Content-Type: ${file.mimeType}$lineEnd")
            out.writeBytes("Content-Transfer-Encoding: binary$lineEnd")
            out.writeBytes(lineEnd)
            out.write(file.bytes)
            out.writeBytes(lineEnd)

            out.writeBytes(twoHyphens + boundary + twoHyphens + lineEnd)
            out.flush()
        }

        val bodyBytes = bodyOut.toByteArray()
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            doInput = true
            useCaches = false
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            setRequestProperty("Content-Length", bodyBytes.size.toString())
            headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }

        return try {
            conn.outputStream.use { os ->
                os.write(bodyBytes)
                os.flush()
            }
            val code = conn.responseCode
            val stream: InputStream? = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            code to responseText
        } finally {
            conn.disconnect()
        }
    }
}
