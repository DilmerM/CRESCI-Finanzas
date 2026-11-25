package com.cresci.finanzas.core.network.api

import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable

@Serializable
data class SyncEventRequest(
    val eventType: String,
    val payloadJson: String,
)

class SyncApiImpl(
    private val httpClient: HttpClient,
    private val baseUrl: String = "https://api.cresci.app",
) : SyncApi {

    override suspend fun push(eventType: String, payloadJson: String): Result<Unit> = runCatching {
        val response = httpClient.post("$baseUrl/api/sync/events") {
            contentType(ContentType.Application.Json)
            setBody(SyncEventRequest(eventType = eventType, payloadJson = payloadJson))
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException("Sync API error: ${response.status}")
        }
    }
}
