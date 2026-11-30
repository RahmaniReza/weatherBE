package com.reza.di

import io.ktor.server.application.*

fun appModules(application: Application) = listOf(
    coreModule(application),
    databaseModule,
    securityModule,
    repositoryModule,
    serviceModule
)
