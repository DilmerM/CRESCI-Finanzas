package com.cresci.finanzas.core.database.di

import com.cresci.finanzas.core.database.CresciDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single { CresciDatabase.create(androidContext()) }
    single { get<CresciDatabase>().transactionDao() }
    single { get<CresciDatabase>().customerDao() }
    single { get<CresciDatabase>().receivableEntryDao() }
    single { get<CresciDatabase>().productDao() }
    single { get<CresciDatabase>().stockMovementDao() }
    single { get<CresciDatabase>().supplierDao() }
    single { get<CresciDatabase>().outboxDao() }
}
