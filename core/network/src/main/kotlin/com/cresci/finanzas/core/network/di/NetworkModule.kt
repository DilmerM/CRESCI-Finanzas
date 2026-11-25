package com.cresci.finanzas.core.network.di

import com.cresci.finanzas.core.network.api.SyncApi
import com.cresci.finanzas.core.network.api.SyncApiImpl
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.dsl.module

val networkModule = module {
    single {
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                        encodeDefaults = true
                    }
                )
            }
            install(Logging) {
                level = LogLevel.INFO
            }
        }
    }

    single<SyncApi> {
        SyncApiImpl(
            httpClient = get()
        )
    }
}
