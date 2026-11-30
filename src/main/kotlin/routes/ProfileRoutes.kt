package com.reza.routes

import com.reza.models.ApiException
import com.reza.models.GenericResponse
import com.reza.models.UpdateProfileRequest
import com.reza.repository.ProfileRepository
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject

fun Route.profileRoutes() {
    val profileRepository by inject<ProfileRepository>()

    authenticate("auth-jwt") {
        route("/profile") {
            get {
                val userId = call.requireUserId()
                val profile = profileRepository.getProfileByUserId(userId)
                if (profile == null) {
                    call.respond(HttpStatusCode.NotFound, GenericResponse("Profile not found"))
                    return@get
                }
                call.respond(HttpStatusCode.OK, profile)
            }

            put {
                val userId = call.requireUserId()
                val req = call.receive<UpdateProfileRequest>()

                req.temperatureUnit?.let { rawUnit ->
                    val normalized = rawUnit.trim().uppercase()
                    if (normalized != "C" && normalized != "F") {
                        throw ApiException(HttpStatusCode.BadRequest.value, "temperatureUnit must be 'C' or 'F'")
                    }
                }
                req.defaultCity?.let { city ->
                    if (city.isBlank()) {
                        throw ApiException(HttpStatusCode.BadRequest.value, "defaultCity cannot be blank")
                    }
                }

                val updated = profileRepository.updateProfile(userId, req)
                if (updated == null) {
                    call.respond(HttpStatusCode.NotFound, GenericResponse("Profile not found"))
                    return@put
                }
                call.respond(HttpStatusCode.OK, updated)
            }
        }
    }
}
