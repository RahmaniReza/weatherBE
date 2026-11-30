package com.reza.plugins

import com.reza.models.ApiException
import com.reza.models.GenericResponse
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import org.slf4j.LoggerFactory

fun Application.configureStatusPages() {
    val logger = LoggerFactory.getLogger("StatusPages")

    install(StatusPages) {
        exception<ApiException> { call, cause ->
            logger.warn("API error on [{} {}]: {} ({})", call.request.httpMethod.value, call.request.uri, cause.message, cause.statusCode)
            val status = HttpStatusCode.fromValue(cause.statusCode)
            call.respond(status, GenericResponse(cause.message))
        }

        exception<BadRequestException> { call, cause ->
            logger.warn("Bad request on [{} {}]: {}", call.request.httpMethod.value, call.request.uri, cause.message)
            call.respond(HttpStatusCode.BadRequest, GenericResponse(cause.message ?: "Invalid request body"))
        }

        exception<Throwable> { call, cause ->
            logger.error("Unhandled error on [{} {}]: {}", call.request.httpMethod.value, call.request.uri, cause.message, cause)
            call.respond(HttpStatusCode.InternalServerError, GenericResponse("An unexpected server error occurred"))
        }

        status(HttpStatusCode.NotFound) { call, status ->
            call.respond(status, GenericResponse("Route '${call.request.uri}' not found"))
        }
    }
}
