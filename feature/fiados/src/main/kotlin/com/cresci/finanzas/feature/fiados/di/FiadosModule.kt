package com.cresci.finanzas.feature.fiados.di

import com.cresci.finanzas.core.domain.usecase.ChargeReceivableUseCase
import com.cresci.finanzas.core.domain.usecase.PayReceivableUseCase
import com.cresci.finanzas.core.model.UuidV7
import com.cresci.finanzas.feature.fiados.CustomerDetailViewModel
import com.cresci.finanzas.feature.fiados.FiadosViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val fiadosModule = module {
    factory {
        ChargeReceivableUseCase(
            repository = get(),
            idGenerator = { UuidV7.generate() },
        )
    }

    factory {
        PayReceivableUseCase(
            repository = get(),
            idGenerator = { UuidV7.generate() },
        )
    }

    viewModel {
        FiadosViewModel(
            customerRepository = get(),
            receivableRepository = get(),
            chargeReceivable = get(),
            payReceivable = get(),
            businessId = "demo-business",
        )
    }

    viewModel { params ->
        CustomerDetailViewModel(
            customerRepository = get(),
            receivableRepository = get(),
            chargeReceivable = get(),
            payReceivable = get(),
            customerId = params.get(),
        )
    }
}
