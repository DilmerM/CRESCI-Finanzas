package com.cresci.finanzas.core.media.di

import com.cresci.finanzas.core.media.ProductImageStorage
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val mediaModule = module {
    single { ProductImageStorage(androidContext()) }
}
