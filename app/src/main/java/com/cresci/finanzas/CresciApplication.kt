package com.cresci.finanzas

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.cresci.finanzas.core.data.di.dataModule
import com.cresci.finanzas.core.data.di.jsonModule
import com.cresci.finanzas.core.database.di.databaseModule
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.media.di.mediaModule
import com.cresci.finanzas.core.network.di.networkModule
import com.cresci.finanzas.core.sync.OutboxSyncWorker
import com.cresci.finanzas.di.appModule
import com.cresci.finanzas.feature.asistente.di.asistenteModule
import com.cresci.finanzas.feature.auth.di.authModule
import com.cresci.finanzas.feature.caja.di.cajaModule
import com.cresci.finanzas.feature.fiados.di.fiadosModule
import com.cresci.finanzas.feature.inventario.di.inventarioModule
import com.cresci.finanzas.feature.proveedores.di.proveedoresModule
import com.cresci.finanzas.feature.reportes.di.reportesModule
import com.cresci.finanzas.core.domain.repository.TransactionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level
import java.util.concurrent.TimeUnit

class CresciApplication : Application() {

    private val warmupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // ── Koin DI ──────────────────────────────────────────────────────────────
        startKoin {
            androidLogger(Level.ERROR)
            androidContext(this@CresciApplication)
            modules(
                // Infraestructura
                jsonModule,
                databaseModule,
                networkModule,
                mediaModule,
                dataModule,
                // Features
                authModule,
                cajaModule,
                fiadosModule,
                reportesModule,
                inventarioModule,
                proveedoresModule,
                asistenteModule,
                // App-level ViewModels
                appModule,
            )
        }

        // ── Outbox sync periódico (cada 15 min cuando hay red) ───────────────────
        val syncRequest = PeriodicWorkRequestBuilder<OutboxSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            OutboxSyncWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest,
        )

        // Pre-calentar Room DB y SharedPreferences en segundo plano para navegación sin esperas
        warmupScope.launch {
            getSharedPreferences("cresci_prefs", MODE_PRIVATE)
            runCatching { get<TransactionRepository>().observeAll("demo-business").first() }
            runCatching { get<ProductRepository>().ensureSeeded("demo-business") }
        }
    }
}
