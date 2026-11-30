package com.reza.service

import com.reza.models.ApiException
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.*

class WeatherApiServiceTest {

    private fun createMockClient(handler: suspend MockRequestHandleScope.(io.ktor.client.request.HttpRequestData) -> io.ktor.client.request.HttpResponseData): HttpClient {
        return HttpClient(MockEngine { request -> handler(request) }) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    }

    @Test
    fun `getCurrentWeather parses WeatherAPI response and honors preferred unit`() = runBlocking {
        val mockJson = """
            {
              "location": {
                "name": "London",
                "region": "City of London, Greater London",
                "country": "United Kingdom",
                "lat": 51.52,
                "lon": -0.11,
                "tz_id": "Europe/London",
                "localtime": "2026-11-30 09:00"
              },
              "current": {
                "temp_c": 10.5,
                "temp_f": 50.9,
                "feelslike_c": 8.0,
                "feelslike_f": 46.4,
                "humidity": 78,
                "wind_kph": 15.1,
                "is_day": 1,
                "uv": 1.5,
                "condition": {
                  "text": "Partly cloudy",
                  "icon": "//cdn.weatherapi.com/weather/64x64/day/116.png",
                  "code": 1003
                },
                "last_updated": "2026-11-30 09:00"
              }
            }
        """.trimIndent()

        var capturedUrl = ""
        val client = createMockClient { req ->
            capturedUrl = req.url.toString()
            respond(
                content = mockJson,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        val service = WeatherApiService(
            httpClient = client,
            config = WeatherApiConfig(apiKey = "test-key", baseUrl = "https://api.weatherapi.com/v1")
        )

        val resultF = service.getCurrentWeather(query = "London", unit = "F", aqi = false)
        assertTrue(capturedUrl.contains("key=test-key"))
        assertTrue(capturedUrl.contains("q=London"))
        assertEquals("F", resultF.preferredUnit)
        assertEquals(50.9, resultF.temperature)
        assertEquals(46.4, resultF.feelsLike)
        assertEquals("Partly cloudy", resultF.condition.text)
    }

    @Test
    fun `getCurrentWeather maps WeatherAPI 400 error into ApiException`() = runBlocking {
        val errorJson = """
            {
              "error": {
                "code": 1006,
                "message": "No matching location found."
              }
            }
        """.trimIndent()

        val client = createMockClient {
            respond(
                content = errorJson,
                status = HttpStatusCode.BadRequest,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            )
        }

        val service = WeatherApiService(
            httpClient = client,
            config = WeatherApiConfig(apiKey = "test-key", baseUrl = "https://api.weatherapi.com/v1")
        )

        val ex = assertFailsWith<ApiException> {
            service.getCurrentWeather(query = "UnknownCityXYZ", unit = "C")
        }
        assertEquals(400, ex.statusCode)
        assertEquals("No matching location found.", ex.message)
    }
}
