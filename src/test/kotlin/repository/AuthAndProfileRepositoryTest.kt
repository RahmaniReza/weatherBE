package com.reza.repository

import com.reza.models.UpdateProfileRequest
import com.reza.plugins.DatabaseConfig
import com.reza.plugins.DatabaseFactory
import kotlinx.coroutines.runBlocking
import java.util.UUID
import kotlin.test.*

class AuthAndProfileRepositoryTest {

    private lateinit var dbFactory: DatabaseFactory
    private lateinit var authRepository: ExposedAuthRepository
    private lateinit var profileRepository: ExposedProfileRepository

    @BeforeTest
    fun setUp() {
        val dbName = "test_weather_${UUID.randomUUID().toString().replace("-", "_")}"
        dbFactory = DatabaseFactory(
            DatabaseConfig(
                driver = "org.h2.Driver",
                url = "jdbc:h2:mem:$dbName;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE",
                user = "sa",
                pass = "",
                maxPoolSize = 5,
                transactionIsolation = "TRANSACTION_READ_COMMITTED"
            )
        ).apply { init() }

        authRepository = ExposedAuthRepository(dbFactory)
        profileRepository = ExposedProfileRepository(dbFactory)
    }

    @AfterTest
    fun tearDown() {
        dbFactory.close()
    }

    @Test
    fun `register creates user and persisted profile atomically`() = runBlocking {
        val created = authRepository.createUserWithProfile(
            email = "Alice@Example.com",
            passwordHash = "hashed_pw",
            fullName = "Alice",
            defaultCity = "Paris",
            temperatureUnit = "c"
        )

        assertEquals("alice@example.com", created.user.email)
        assertEquals("Alice", created.profile.fullName)
        assertEquals("Paris", created.profile.defaultCity)
        assertEquals("C", created.profile.temperatureUnit)

        val fetchedUser = authRepository.findUserByEmail("alice@example.com")
        assertNotNull(fetchedUser)
        assertEquals(created.user.id, fetchedUser.id)

        val fetchedProfile = profileRepository.getProfileByUserId(created.user.id)
        assertNotNull(fetchedProfile)
        assertEquals("Paris", fetchedProfile.defaultCity)
    }

    @Test
    fun `updateProfile updates only provided fields and persists changes`() = runBlocking {
        val created = authRepository.createUserWithProfile(
            email = "bob@example.com",
            passwordHash = "hashed_pw",
            fullName = "Bob",
            defaultCity = "London",
            temperatureUnit = "C"
        )

        val updated = profileRepository.updateProfile(
            userId = created.user.id,
            request = UpdateProfileRequest(
                bio = "Storm chaser",
                defaultCity = "Tokyo",
                temperatureUnit = "F"
            )
        )

        assertNotNull(updated)
        assertEquals("Bob", updated.fullName)
        assertEquals("Storm chaser", updated.bio)
        assertEquals("Tokyo", updated.defaultCity)
        assertEquals("F", updated.temperatureUnit)

        val reloaded = profileRepository.getProfileByUserId(created.user.id)
        assertNotNull(reloaded)
        assertEquals("Tokyo", reloaded.defaultCity)
        assertEquals("F", reloaded.temperatureUnit)
    }
}
