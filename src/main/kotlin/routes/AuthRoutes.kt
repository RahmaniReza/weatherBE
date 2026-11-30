package com.reza.routes

import com.reza.models.*
import com.reza.repository.AuthRepository
import com.reza.repository.ProfileRepository
import com.reza.security.JwtService
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject

fun Route.authRoutes() {
    val authRepository by inject<AuthRepository>()
    val profileRepository by inject<ProfileRepository>()
    val jwtService by inject<JwtService>()

    route("/auth") {
        post("/register") {
            val req = call.receive<RegisterRequest>()
            val email = req.email.trim().lowercase()

            if (!email.contains("@") || !email.contains(".")) {
                throw ApiException(HttpStatusCode.BadRequest.value, "Please provide a valid email address")
            }
            if (req.password.length < 6) {
                throw ApiException(HttpStatusCode.BadRequest.value, "Password must be at least 6 characters long")
            }
            val unit = req.temperatureUnit.trim().uppercase()
            if (unit != "C" && unit != "F") {
                throw ApiException(HttpStatusCode.BadRequest.value, "temperatureUnit must be 'C' or 'F'")
            }

            if (authRepository.findUserByEmail(email) != null) {
                call.respond(HttpStatusCode.Conflict, GenericResponse("Email is already registered"))
                return@post
            }

            val passwordHash = jwtService.hashPassword(req.password)
            val created = authRepository.createUserWithProfile(
                email = email,
                passwordHash = passwordHash,
                fullName = req.fullName,
                defaultCity = req.defaultCity,
                temperatureUnit = unit
            )

            val token = jwtService.generateToken(created.user.id, created.user.email)
            call.respond(
                HttpStatusCode.Created,
                AuthResponse(
                    token = token,
                    user = UserSummary(id = created.user.id, email = created.user.email),
                    profile = created.profile
                )
            )
        }

        post("/login") {
            val req = call.receive<LoginRequest>()
            val email = req.email.trim().lowercase()
            val user = authRepository.findUserByEmail(email)

            if (user == null || !jwtService.verifyPassword(req.password, user.passwordHash)) {
                call.respond(HttpStatusCode.Unauthorized, GenericResponse("Invalid email or password"))
                return@post
            }

            val profile = profileRepository.getProfileByUserId(user.id)
                ?: throw ApiException(HttpStatusCode.InternalServerError.value, "User profile missing")

            val token = jwtService.generateToken(user.id, user.email)
            call.respond(
                HttpStatusCode.OK,
                AuthResponse(
                    token = token,
                    user = UserSummary(id = user.id, email = user.email),
                    profile = profile
                )
            )
        }
    }
}
