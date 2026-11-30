package com.reza.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- External WeatherAPI.com DTOs ---

@Serializable
data class WeatherApiCurrentResponse(
    val location: WeatherLocationDto,
    val current: WeatherCurrentDto
)

@Serializable
data class WeatherApiForecastResponse(
    val location: WeatherLocationDto,
    val current: WeatherCurrentDto,
    val forecast: ForecastContainerDto
)

@Serializable
data class WeatherLocationDto(
    val name: String,
    val region: String = "",
    val country: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    @SerialName("tz_id") val tzId: String = "",
    val localtime: String = ""
)

@Serializable
data class WeatherCurrentDto(
    @SerialName("temp_c") val tempC: Double,
    @SerialName("temp_f") val tempF: Double,
    @SerialName("feelslike_c") val feelsLikeC: Double,
    @SerialName("feelslike_f") val feelsLikeF: Double,
    val humidity: Int,
    @SerialName("wind_kph") val windKph: Double = 0.0,
    @SerialName("wind_mph") val windMph: Double = 0.0,
    @SerialName("is_day") val isDay: Int = 1,
    val uv: Double = 0.0,
    val condition: WeatherConditionDto,
    @SerialName("last_updated") val lastUpdated: String = ""
)

@Serializable
data class WeatherConditionDto(
    val text: String,
    val icon: String,
    val code: Int = 0
)

@Serializable
data class ForecastContainerDto(
    val forecastday: List<ForecastDayContainerDto>
)

@Serializable
data class ForecastDayContainerDto(
    val date: String,
    val day: ForecastDayDto
)

@Serializable
data class ForecastDayDto(
    @SerialName("maxtemp_c") val maxTempC: Double,
    @SerialName("maxtemp_f") val maxTempF: Double,
    @SerialName("mintemp_c") val minTempC: Double,
    @SerialName("mintemp_f") val minTempF: Double,
    @SerialName("avgtemp_c") val avgTempC: Double,
    @SerialName("avgtemp_f") val avgTempF: Double,
    @SerialName("daily_chance_of_rain") val dailyChanceOfRain: Int = 0,
    val condition: WeatherConditionDto
)

@Serializable
data class LocationSearchItemDto(
    val id: Long = 0,
    val name: String,
    val region: String = "",
    val country: String = "",
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val url: String = ""
)

@Serializable
data class WeatherApiErrorWrapper(
    val error: WeatherApiErrorDetail
)

@Serializable
data class WeatherApiErrorDetail(
    val code: Int,
    val message: String
)

// --- Backend Response DTOs ---

@Serializable
data class CurrentWeatherResponse(
    val location: WeatherLocationDto,
    val preferredUnit: String,
    val temperature: Double,
    val feelsLike: Double,
    val temperatureC: Double,
    val temperatureF: Double,
    val humidity: Int,
    val windKph: Double,
    val uv: Double,
    val isDay: Boolean,
    val condition: WeatherConditionDto,
    val lastUpdated: String
)

@Serializable
data class ForecastDaySummary(
    val date: String,
    val maxTemp: Double,
    val minTemp: Double,
    val avgTemp: Double,
    val chanceOfRainPercent: Int,
    val condition: WeatherConditionDto
)

@Serializable
data class ForecastWeatherResponse(
    val location: WeatherLocationDto,
    val preferredUnit: String,
    val current: CurrentWeatherResponse,
    val days: List<ForecastDaySummary>
)
