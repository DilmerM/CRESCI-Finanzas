package com.cresci.finanzas.feature.caja.di

import com.cresci.finanzas.core.domain.usecase.RecordTransactionUseCase
import com.cresci.finanzas.core.domain.usecase.ReverseTransactionUseCase
import com.cresci.finanzas.core.model.UuidV7
import com.cresci.finanzas.feature.caja.CajaViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val cajaModule = module {
    factory {
        RecordTransactionUseCase(
            repository = get(),
            idGenerator = { UuidV7.generate() },
            businessId = "demo-business",
        )
    }

    factory {
        ReverseTransactionUseCase(
            repository = get(),
        )
    }

    viewModel {
        CajaViewModel(
            recordTransaction = get(),
            reverseTransaction = get(),
            transactionRepository = get(),
            businessId = "demo-business",
        )
    }
}
