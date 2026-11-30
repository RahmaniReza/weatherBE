package com.reza.models

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val email: String,
    val password: String,
    val fullName: String = "",
    val defaultCity: String = "London",
    val temperatureUnit: String = "C"
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String
)

@Serializable
data class UserSummary(
    val id: Int,
    val email: String
)

@Serializable
data class AuthResponse(
    val token: String,
    val user: UserSummary,
    val profile: UserProfileDto
)
