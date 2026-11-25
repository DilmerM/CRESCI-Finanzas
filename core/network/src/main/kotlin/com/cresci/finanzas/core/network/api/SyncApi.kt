package com.cresci.finanzas.core.network.api

interface SyncApi {
    suspend fun push(eventType: String, payloadJson: String): Result<Unit>
}
