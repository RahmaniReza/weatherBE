package com.reza.di

import com.reza.service.WeatherApiConfig
import com.reza.service.WeatherApiService
import com.reza.service.WeatherService
import io.ktor.server.application.*
import org.koin.dsl.module

val serviceModule = module {
    single {
        val environment: ApplicationEnvironment = get()
        val config = environment.config.config("weatherapi")

        WeatherApiConfig(
            apiKey = config.property("key").getString(),
            baseUrl = config.property("baseUrl").getString()
        )
    }

    single<WeatherService> {
        WeatherApiService(
            httpClient = get(),
            config = get()
        )
    }
}
