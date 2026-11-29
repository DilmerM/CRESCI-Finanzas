package com.cresci.finanzas.core.data.di

import com.cresci.finanzas.core.data.repository.CustomerRepositoryImpl
import com.cresci.finanzas.core.data.repository.ProductRepositoryImpl
import com.cresci.finanzas.core.data.repository.StockMovementRepositoryImpl
import com.cresci.finanzas.core.data.repository.SupplierRepositoryImpl
import com.cresci.finanzas.core.domain.repository.StockMovementRepository
import com.cresci.finanzas.core.domain.repository.SupplierRepository
import com.cresci.finanzas.core.data.repository.ReceivableRepositoryImpl
import com.cresci.finanzas.core.data.repository.TransactionRepositoryImpl
import com.cresci.finanzas.core.domain.repository.CustomerRepository
import com.cresci.finanzas.core.domain.repository.ProductRepository
import com.cresci.finanzas.core.domain.repository.ReceivableRepository
import com.cresci.finanzas.core.domain.repository.TransactionRepository
import org.koin.dsl.module

val dataModule = module {
    single<TransactionRepository> {
        TransactionRepositoryImpl(
            transactionDao = get(),
            outboxDao = get(),
            db = get(),
            json = get(),
        )
    }

    single<ReceivableRepository> {
        ReceivableRepositoryImpl(
            receivableEntryDao = get(),
            outboxDao = get(),
            db = get(),
            json = get(),
        )
    }

    single<CustomerRepository> {
        CustomerRepositoryImpl(
            customerDao = get(),
        )
    }

    single<ProductRepository> {
        ProductRepositoryImpl(
            productDao = get(),
            json = get(),
        )
    }

    single<StockMovementRepository> {
        StockMovementRepositoryImpl(
            stockMovementDao = get(),
        )
    }

    single<SupplierRepository> {
        SupplierRepositoryImpl(
            supplierDao = get(),
        )
    }
}
