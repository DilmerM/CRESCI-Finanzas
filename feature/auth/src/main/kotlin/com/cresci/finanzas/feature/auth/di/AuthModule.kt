package com.cresci.finanzas.feature.auth.di

import com.cresci.finanzas.feature.auth.data.AuthSessionStore
import com.cresci.finanzas.feature.auth.viewmodel.AuthSessionViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val authModule = module {
    single { AuthSessionStore(androidContext()) }
    viewModel { AuthSessionViewModel(get()) }
}
