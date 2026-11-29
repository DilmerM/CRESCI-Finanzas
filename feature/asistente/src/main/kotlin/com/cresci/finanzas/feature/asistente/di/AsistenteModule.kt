package com.cresci.finanzas.feature.asistente.di

import com.cresci.finanzas.feature.asistente.AsistenteViewModel
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val asistenteModule = module {
    viewModel {
        AsistenteViewModel(
            application = androidApplication(),
            transactionRepository = get(),
            productRepository = get(),
            stockMovementRepository = get(),
            customerRepository = get(),
            receivableRepository = get(),
            supplierRepository = get(),
        )
    }
}
