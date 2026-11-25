package com.cresci.finanzas.di

import com.cresci.finanzas.ui.caja.IngresoInventarioViewModel
import com.cresci.finanzas.ui.caja.VentaProductosViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Módulo Koin para ViewModels que viven en el módulo :app. */
val appModule = module {
    viewModel { IngresoInventarioViewModel(get(), get()) }
    viewModel { VentaProductosViewModel(get()) }
}
