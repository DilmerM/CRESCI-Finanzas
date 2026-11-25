package com.cresci.finanzas.core.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.cresci.finanzas.core.database.dao.OutboxDao
import com.cresci.finanzas.core.network.api.SyncApi
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Envía los eventos pendientes del outbox al backend.
 * Se ejecuta con constraints de red (NetworkType.CONNECTED).
 * La operación es idempotente: si falla, WorkManager reintenta.
 */
class OutboxSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {

    private val outboxDao: OutboxDao by inject()
    private val syncApi: SyncApi by inject()

    override suspend fun doWork(): Result {
        val pending = outboxDao.pendingBatch()
        if (pending.isEmpty()) return Result.success()

        for (event in pending) {
            try {
                val syncResult = syncApi.push(event.eventType, event.payloadJson)
                if (syncResult.isSuccess) {
                    outboxDao.delete(event.id)
                } else {
                    outboxDao.incrementAttempts(event.id)
                    return Result.retry()
                }
            } catch (e: Exception) {
                outboxDao.incrementAttempts(event.id)
                return Result.retry()
            }
        }
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "outbox_sync"
    }
}
