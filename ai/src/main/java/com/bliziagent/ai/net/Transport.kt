package com.bliziagent.ai.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

data class HttpResult(val code: Int, val body: String)

/**
 * Thin HTTP wrapper so providers stay testable and timeouts are owned in one place.
 * No retries here: recovery policy belongs to the engine, not the transport.
 */
class Transport(
    private val client: OkHttpClient = defaultClient
) {
    suspend fun postJson(
        url: String,
        json: String,
        headers: Map<String, String>
    ): Result<HttpResult> = withContext(Dispatchers.IO) {
        try {
            val builder = Request.Builder()
                .url(url)
                .post(json.toRequestBody(JSON))
            headers.forEach { (k, v) -> builder.addHeader(k, v) }
            client.newCall(builder.build()).execute().use { resp ->
                Result.success(HttpResult(resp.code, resp.body?.string().orEmpty()))
            }
        } catch (e: IOException) {
            Result.failure(e)
        }
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()

        val defaultClient: OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
