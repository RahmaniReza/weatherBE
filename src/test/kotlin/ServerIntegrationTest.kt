package com.reza

import com.reza.models.*
import com.reza.plugins.*
import com.reza.repository.ExposedAuthRepository
import com.reza.repository.ExposedProfileRepository
import com.reza.repository.AuthRepository
import com.reza.repository.ProfileRepository
import com.reza.security.JwtService
import com.reza.security.JwtServiceImpl
import com.reza.service.WeatherService
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation as ClientContentNegotiation
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.Json
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import java.util.UUID
import kotlin.test.*

class ServerIntegrationTest {

    private class FakeWeatherService : WeatherService {
        var lastQueriedCity: String? = null
        var lastQueriedUnit: String? = null

        override suspend fun getCurrentWeather(query: String, unit: String, aqi: Boolean): CurrentWeatherResponse {
            lastQueriedCity = query
            lastQueriedUnit = unit
            return CurrentWeatherResponse(
                location = WeatherLocationDto(name = query, country = "TestLand"),
                preferredUnit = unit,
                temperature = if (unit == "F") 68.0 else 20.0,
                feelsLike = if (unit == "F") 66.2 else 19.0,
                temperatureC = 20.0,
                temperatureF = 68.0,
                humidity = 50,
                windKph = 10.0,
                uv = 3.0,
                isDay = true,
                condition = WeatherConditionDto(text = "Sunny", icon = "//icon.png", code = 1000),
                lastUpdated = "2026-11-30 10:00"
            )
        }

        override suspend fun getForecast(query: String, days: Int, unit: String, aqi: Boolean): ForecastWeatherResponse {
            lastQueriedCity = query
            lastQueriedUnit = unit
            val current = getCurrentWeather(query, unit, aqi)
            return ForecastWeatherResponse(
                location = current.location,
                preferredUnit = unit,
                current = current,
                days = listOf(
                    ForecastDaySummary(
                        date = "2026-11-30",
                        maxTemp = if (unit == "F") 72.0 else 22.0,
                        minTemp = if (unit == "F") 59.0 else 15.0,
                        avgTemp = if (unit == "F") 65.0 else 18.5,
                        chanceOfRainPercent = 10,
                        condition = current.condition
                    )
                )
            )
        }

        override suspend fun searchLocations(query: String): List<LocationSearchItemDto> {
            return listOf(LocationSearchItemDto(id = 1, name = query, country = "TestLand"))
        }
    }

    private fun Application.configureTestApp(fakeWeather: FakeWeatherService): DatabaseFactory {
        val dbName = "integration_${UUID.randomUUID().toString().replace("-", "_")}"
        val dbFactory = DatabaseFactory(
            DatabaseConfig(
                driver = "org.h2.Driver",
                url = "jdbc:h2:mem:$dbName;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
                user = "sa",
                pass = "",
                maxPoolSize = 5,
                transactionIsolation = "TRANSACTION_READ_COMMITTED"
            )
        )

        configureLogging()
        configureStatusPages()
        configureSerialization()
        install(Koin) {
            modules(
                module {
                    single { dbFactory }
                    single<JwtService> {
                        JwtServiceImpl(
                            secret = "test-jwt-secret-123456",
                            issuer = "com.reza.weather",
                            audience = "weather-users"
                        )
                    }
                    single<AuthRepository> { ExposedAuthRepository(dbFactory = get()) }
                    single<ProfileRepository> { ExposedProfileRepository(dbFactory = get()) }
                    single<WeatherService> { fakeWeather }
                }
            )
        }
        configureDatabase()
        configureSecurity()
        configureRouting()
        return dbFactory
    }

    @Test
    fun `full auth, profile persistence, and weather flow`() = testApplication {
        val fakeWeather = FakeWeatherService()
        application {
            configureTestApp(fakeWeather)
        }

        val httpClient = createClient {
            install(ClientContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }

        // 1. Protected endpoints reject unauthenticated requests
        val unauthResp = httpClient.get("/profile")
        assertEquals(HttpStatusCode.Unauthorized, unauthResp.status)

        // 2. Register creates user + profile and returns token
        val registerResp = httpClient.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(
                RegisterRequest(
                    email = "reza@example.com",
                    password = "secret123",
                    fullName = "Reza",
                    defaultCity = "Tehran",
                    temperatureUnit = "C"
                )
            )
        }
        assertEquals(HttpStatusCode.Created, registerResp.status)
        val authBody = registerResp.body<AuthResponse>()
        assertEquals("Tehran", authBody.profile.defaultCity)
        assertEquals("C", authBody.profile.temperatureUnit)

        // 3. Login returns valid token and persisted profile
        val loginResp = httpClient.post("/auth/login") {
            contentType(ContentType.Application.Json)
            setBody(LoginRequest(email = "reza@example.com", password = "secret123"))
        }
        assertEquals(HttpStatusCode.OK, loginResp.status)
        val token = loginResp.body<AuthResponse>().token

        // 4. Update persisted profile to Paris + Fahrenheit
        val updateResp = httpClient.put("/profile") {
            bearerAuth(token)
            contentType(ContentType.Application.Json)
            setBody(UpdateProfileRequest(defaultCity = "Paris", temperatureUnit = "F", bio = "Traveller"))
        }
        assertEquals(HttpStatusCode.OK, updateResp.status)
        val updatedProfile = updateResp.body<UserProfileDto>()
        assertEquals("Paris", updatedProfile.defaultCity)
        assertEquals("F", updatedProfile.temperatureUnit)
        assertEquals("Traveller", updatedProfile.bio)

        // 5. Weather endpoint uses persisted defaultCity & temperatureUnit automatically
        val weatherResp = httpClient.get("/weather/current") {
            bearerAuth(token)
        }
        assertEquals(HttpStatusCode.OK, weatherResp.status)
        val weatherBody = weatherResp.body<CurrentWeatherResponse>()
        assertEquals("Paris", weatherBody.location.name)
        assertEquals("F", weatherBody.preferredUnit)
        assertEquals(68.0, weatherBody.temperature)
        assertEquals("Paris", fakeWeather.lastQueriedCity)
        assertEquals("F", fakeWeather.lastQueriedUnit)
    }
}
