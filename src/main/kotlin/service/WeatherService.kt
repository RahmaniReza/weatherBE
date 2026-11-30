package com.reza.service

import com.reza.models.*
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.Json

data class WeatherApiConfig(
    val apiKey: String,
    val baseUrl: String
)

interface WeatherService {
    suspend fun getCurrentWeather(query: String, unit: String = "C", aqi: Boolean = false): CurrentWeatherResponse
    suspend fun getForecast(query: String, days: Int = 3, unit: String = "C", aqi: Boolean = false): ForecastWeatherResponse
    suspend fun searchLocations(query: String): List<LocationSearchItemDto>
}

class WeatherApiService(
    private val httpClient: HttpClient,
    private val config: WeatherApiConfig
) : WeatherService {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun getCurrentWeather(query: String, unit: String, aqi: Boolean): CurrentWeatherResponse {
        val response = httpClient.get("${config.baseUrl.trimEnd('/')}/current.json") {
            parameter("key", config.apiKey)
            parameter("q", query)
            parameter("aqi", if (aqi) "yes" else "no")
        }
        val raw = parseOrThrow<WeatherApiCurrentResponse>(response)
        return raw.toCurrentWeatherResponse(unit)
    }

    override suspend fun getForecast(query: String, days: Int, unit: String, aqi: Boolean): ForecastWeatherResponse {
        val boundedDays = days.coerceIn(1, 14)
        val response = httpClient.get("${config.baseUrl.trimEnd('/')}/forecast.json") {
            parameter("key", config.apiKey)
            parameter("q", query)
            parameter("days", boundedDays)
            parameter("aqi", if (aqi) "yes" else "no")
        }
        val raw = parseOrThrow<WeatherApiForecastResponse>(response)
        val useFahrenheit = unit.equals("F", ignoreCase = true)
        val normalizedUnit = if (useFahrenheit) "F" else "C"

        return ForecastWeatherResponse(
            location = raw.location,
            preferredUnit = normalizedUnit,
            current = WeatherApiCurrentResponse(raw.location, raw.current).toCurrentWeatherResponse(normalizedUnit),
            days = raw.forecast.forecastday.map { dayContainer ->
                val d = dayContainer.day
                ForecastDaySummary(
                    date = dayContainer.date,
                    maxTemp = if (useFahrenheit) d.maxTempF else d.maxTempC,
                    minTemp = if (useFahrenheit) d.minTempF else d.minTempC,
                    avgTemp = if (useFahrenheit) d.avgTempF else d.avgTempC,
                    chanceOfRainPercent = d.dailyChanceOfRain,
                    condition = d.condition
                )
            }
        )
    }

    override suspend fun searchLocations(query: String): List<LocationSearchItemDto> {
        val response = httpClient.get("${config.baseUrl.trimEnd('/')}/search.json") {
            parameter("key", config.apiKey)
            parameter("q", query)
        }
        return parseOrThrow(response)
    }

    private suspend inline fun <reified T> parseOrThrow(response: HttpResponse): T {
        if (response.status.isSuccess()) {
            return response.body()
        }

        val bodyText = response.bodyAsText()
        val apiError = runCatching { json.decodeFromString<WeatherApiErrorWrapper>(bodyText) }.getOrNull()
        val message = apiError?.error?.message ?: "WeatherAPI request failed with status ${response.status.value}"

        val mappedStatus = when (response.status) {
            HttpStatusCode.BadRequest -> HttpStatusCode.BadRequest.value
            HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden -> HttpStatusCode.BadGateway.value
            else -> HttpStatusCode.BadGateway.value
        }
        throw ApiException(mappedStatus, message)
    }

    private fun WeatherApiCurrentResponse.toCurrentWeatherResponse(unit: String): CurrentWeatherResponse {
        val useFahrenheit = unit.equals("F", ignoreCase = true)
        return CurrentWeatherResponse(
            location = location,
            preferredUnit = if (useFahrenheit) "F" else "C",
            temperature = if (useFahrenheit) current.tempF else current.tempC,
            feelsLike = if (useFahrenheit) current.feelsLikeF else current.feelsLikeC,
            temperatureC = current.tempC,
            temperatureF = current.tempF,
            humidity = current.humidity,
            windKph = current.windKph,
            uv = current.uv,
            isDay = current.isDay == 1,
            condition = current.condition,
            lastUpdated = current.lastUpdated
        )
    }
}
