package com.reza.routes

import com.reza.models.ApiException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*

fun ApplicationCall.requireUserId(): Int {
    return principal<JWTPrincipal>()
        ?.payload
        ?.getClaim("userId")
        ?.asInt()
        ?: throw ApiException(HttpStatusCode.Unauthorized.value, "Unauthorized")
}
