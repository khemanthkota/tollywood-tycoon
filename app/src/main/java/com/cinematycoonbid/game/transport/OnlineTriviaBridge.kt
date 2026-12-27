package com.cinematycoonbid.game

import android.webkit.JavascriptInterface
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI

/** The bundled host page calls the test Worker without exposing Android bridges to remote pages. */
internal class OnlineTriviaBridge(private val debug: Boolean) {
    @JavascriptInterface
    fun post(origin: String, path: String, token: String, body: String): String {
        return try {
            val url = URI(origin)
            val hostname = url.host.orEmpty()
            val online = url.scheme == "https" && url.port == -1 &&
                (hostname.matches(Regex("cinema-tycoon-online-trivia-test\\.[a-z0-9-]+\\.workers\\.dev")) ||
                    hostname.matches(Regex("[a-z0-9-]+\\.trycloudflare\\.com")))
            val local = debug && url.scheme == "http" && hostname in setOf("127.0.0.1", "10.0.2.2") &&
                url.port in 1..65535
            require((online || local) && url.rawUserInfo == null && url.rawQuery == null &&
                url.rawFragment == null && url.rawPath.isEmpty()) { "Enter the HTTPS test Worker or test tunnel origin." }
            require(path.matches(Regex("/api/rooms(?:/[A-F0-9]{8})?")) &&
                token.matches(Regex("[a-f0-9-]{0,36}")) && body.toByteArray().size <= 2048) { "Invalid Trivia request." }
            val connection = URI(origin + path).toURL().openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                if (token.isNotEmpty()) connection.setRequestProperty("Authorization", "Bearer $token")
                connection.doOutput = true
                connection.outputStream.use { it.write(body.toByteArray()) }
                val status = connection.responseCode
                val data = (if (status in 200..299) connection.inputStream else connection.errorStream)
                    ?.bufferedReader()?.use { reader ->
                        val output = CharArray(16_384)
                        var count = 0
                        while (count < output.size) {
                            val read = reader.read(output, count, output.size - count)
                            if (read == -1) break
                            count += read
                        }
                        require(count < output.size) { "Unexpected test server response." }
                        JSONObject(String(output, 0, count))
                    } ?: JSONObject().put("error", "The test server returned HTTP $status.")
                data.put("httpStatus", status).toString()
            } finally {
                connection.disconnect()
            }
        } catch (error: IllegalArgumentException) {
            JSONObject().put("error", error.message ?: "Invalid request.").toString()
        } catch (_: Exception) {
            JSONObject().put("error", "Unable to reach the Online Trivia test server.").toString()
        }
    }
}
