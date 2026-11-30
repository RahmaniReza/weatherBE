package com.reza.models

import kotlinx.serialization.Serializable

@Serializable
data class GenericResponse(
    val message: String
)

class ApiException(
    val statusCode: Int,
    override val message: String
) : RuntimeException(message)
