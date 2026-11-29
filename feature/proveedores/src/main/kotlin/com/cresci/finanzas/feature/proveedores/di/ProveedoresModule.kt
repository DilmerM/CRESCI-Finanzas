package com.cresci.finanzas.feature.proveedores.di

import com.cresci.finanzas.feature.proveedores.ProveedoresViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val proveedoresModule = module {
    viewModel {
        ProveedoresViewModel(
            supplierRepository = get(),
            productRepository = get(),
            stockMovementRepository = get(),
            businessId = "demo-business",
        )
    }
}
