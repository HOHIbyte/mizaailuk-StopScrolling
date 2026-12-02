package com.mizaailuk.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object DriveSyncClient {
    suspend fun syncWithDrive(accessToken: String, localJson: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val query = URLEncoder.encode("name='mizaailuk_sync.json' and trashed=false", "UTF-8")
                val listUrl = URL("https://www.googleapis.com/drive/v3/files?q=$query&fields=files(id,name)")
                val listConn = (listUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Authorization", "Bearer $accessToken")
                }
                if (listConn.responseCode !in 200..299) {
                    return@withContext Result.failure(RuntimeException("Drive auth failed (${listConn.responseCode})"))
                }
                val body = listConn.inputStream.bufferedReader().use { it.readText() }
                val files = JSONObject(body).optJSONArray("files")
                val existingId = if (files != null && files.length() > 0) files.optJSONObject(0)?.optString("id") else null

                var remoteContent: String? = null
                if (!existingId.isNullOrBlank()) {
                    val dlUrl = URL("https://www.googleapis.com/drive/v3/files/$existingId?alt=media")
                    val dlConn = (dlUrl.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        setRequestProperty("Authorization", "Bearer $accessToken")
                    }
                    if (dlConn.responseCode in 200..299) {
                        remoteContent = dlConn.inputStream.bufferedReader().use { it.readText() }
                    }
                }

                if (!existingId.isNullOrBlank()) {
                    val upUrl = URL("https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=media")
                    val upConn = (upUrl.openConnection() as HttpURLConnection).apply {
                        requestMethod = "PATCH"
                        doOutput = true
                        setRequestProperty("Authorization", "Bearer $accessToken")
                        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    }
                    OutputStreamWriter(upConn.outputStream, Charsets.UTF_8).use { it.write(localJson) }
                    if (upConn.responseCode !in 200..299) {
                        return@withContext Result.failure(RuntimeException("Drive update failed (${upConn.responseCode})"))
                    }
                } else {
                    val boundary = "mizaailuk_boundary_158"
                    val meta = JSONObject().put("name", "mizaailuk_sync.json").put("mimeType", "application/json").toString()
                    val crlf = "\r\n"
                    val multipart = "--" + boundary + crlf +
                        "Content-Type: application/json; charset=UTF-8" + crlf + crlf +
                        meta + crlf +
                        "--" + boundary + crlf +
                        "Content-Type: application/json; charset=UTF-8" + crlf + crlf +
                        localJson + crlf +
                        "--" + boundary + "--"
                    val crUrl = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart")
                    val crConn = (crUrl.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        setRequestProperty("Authorization", "Bearer $accessToken")
                        setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
                    }
                    OutputStreamWriter(crConn.outputStream, Charsets.UTF_8).use { it.write(multipart) }
                    if (crConn.responseCode !in 200..299) {
                        return@withContext Result.failure(RuntimeException("Drive upload failed (${crConn.responseCode})"))
                    }
                }

                Result.success(remoteContent ?: "")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
