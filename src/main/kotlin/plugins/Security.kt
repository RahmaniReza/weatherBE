package com.reza.plugins

import com.reza.models.GenericResponse
import com.reza.security.JwtService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import org.koin.ktor.ext.inject

fun Application.configureSecurity() {
    val jwtService by inject<JwtService>()
    val realmName = environment.config.propertyOrNull("jwt.realm")?.getString() ?: "WeatherBackend"

    authentication {
        jwt("auth-jwt") {
            realm = realmName
            verifier(jwtService.makeVerifier())
            validate { credential ->
                val userId = credential.payload.getClaim("userId").asInt()
                val email = credential.payload.getClaim("email").asString()
                if (userId != null && !email.isNullOrBlank()) {
                    JWTPrincipal(credential.payload)
                } else {
                    null
                }
            }
            challenge { _, _ ->
                call.respond(HttpStatusCode.Unauthorized, GenericResponse("Token is missing, invalid, or expired"))
            }
        }
    }
}
