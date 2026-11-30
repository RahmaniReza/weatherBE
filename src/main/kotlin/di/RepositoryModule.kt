package com.reza.di

import com.reza.repository.AuthRepository
import com.reza.repository.ExposedAuthRepository
import com.reza.repository.ExposedProfileRepository
import com.reza.repository.ProfileRepository
import org.koin.dsl.module

val repositoryModule = module {
    single<AuthRepository> { ExposedAuthRepository(dbFactory = get()) }
    single<ProfileRepository> { ExposedProfileRepository(dbFactory = get()) }
}
