package com.reza.routes

import com.reza.models.ApiException
import com.reza.repository.ProfileRepository
import com.reza.service.WeatherService
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject

private data class ResolvedWeatherParams(
    val query: String,
    val unit: String,
    val aqi: Boolean
)

private suspend fun io.ktor.server.application.ApplicationCall.resolveWeatherParams(
    profileRepository: ProfileRepository
): ResolvedWeatherParams {
    val userId = requireUserId()
    val profile = profileRepository.getProfileByUserId(userId)
        ?: throw ApiException(HttpStatusCode.NotFound.value, "User profile not found")

    val query = request.queryParameters["city"]?.trim()?.takeIf { it.isNotEmpty() }
        ?: profile.defaultCity
    val unit = request.queryParameters["unit"]?.trim()?.uppercase()?.takeIf { it == "C" || it == "F" }
        ?: profile.temperatureUnit
    val aqi = request.queryParameters["aqi"]?.toBooleanStrictOrNull() ?: false

    return ResolvedWeatherParams(query = query, unit = unit, aqi = aqi)
}

fun Route.weatherRoutes() {
    val weatherService by inject<WeatherService>()
    val profileRepository by inject<ProfileRepository>()

    authenticate("auth-jwt") {
        route("/weather") {
            get("/current") {
                val params = call.resolveWeatherParams(profileRepository)
                val weather = weatherService.getCurrentWeather(
                    query = params.query,
                    unit = params.unit,
                    aqi = params.aqi
                )
                call.respond(HttpStatusCode.OK, weather)
            }

            get("/forecast") {
                val params = call.resolveWeatherParams(profileRepository)
                val days = call.request.queryParameters["days"]?.toIntOrNull() ?: 3
                val forecast = weatherService.getForecast(
                    query = params.query,
                    days = days,
                    unit = params.unit,
                    aqi = params.aqi
                )
                call.respond(HttpStatusCode.OK, forecast)
            }

            get("/search") {
                val q = call.request.queryParameters["q"]?.trim()
                if (q.isNullOrBlank()) {
                    throw ApiException(HttpStatusCode.BadRequest.value, "Query parameter 'q' is required")
                }

                val results = weatherService.searchLocations(q)
                call.respond(HttpStatusCode.OK, results)
            }
        }
    }
}
