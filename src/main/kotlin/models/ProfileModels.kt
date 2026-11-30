package com.reza.models

import kotlinx.serialization.Serializable

@Serializable
data class UserProfileDto(
    val userId: Int,
    val email: String,
    val fullName: String,
    val bio: String,
    val defaultCity: String,
    val temperatureUnit: String,
    val updatedAt: String
)

@Serializable
data class UpdateProfileRequest(
    val fullName: String? = null,
    val bio: String? = null,
    val defaultCity: String? = null,
    val temperatureUnit: String? = null
)
