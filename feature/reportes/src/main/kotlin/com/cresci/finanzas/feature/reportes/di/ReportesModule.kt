package com.cresci.finanzas.feature.reportes.di

import com.cresci.finanzas.feature.reportes.ReportesViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val reportesModule = module {
    viewModel {
        ReportesViewModel(
            transactionRepository = get(),
            customerRepository = get(),
            receivableRepository = get(),
            businessId = "demo-business",
        )
    }
}
