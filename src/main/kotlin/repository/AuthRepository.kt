package com.reza.repository

import com.reza.db.UserProfilesTable
import com.reza.db.UsersTable
import com.reza.models.UserProfileDto
import com.reza.plugins.DatabaseFactory
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.insertAndGetId
import org.jetbrains.exposed.sql.selectAll
import java.time.Instant

data class UserRecord(
    val id: Int,
    val email: String,
    val passwordHash: String
)

data class CreatedUserWithProfile(
    val user: UserRecord,
    val profile: UserProfileDto
)

interface AuthRepository {
    suspend fun findUserByEmail(email: String): UserRecord?
    suspend fun findUserById(userId: Int): UserRecord?
    suspend fun createUserWithProfile(
        email: String,
        passwordHash: String,
        fullName: String,
        defaultCity: String,
        temperatureUnit: String
    ): CreatedUserWithProfile
}

class ExposedAuthRepository(
    private val dbFactory: DatabaseFactory
) : AuthRepository {

    override suspend fun findUserByEmail(email: String): UserRecord? = dbFactory.dbQuery {
        UsersTable
            .selectAll()
            .where { UsersTable.email eq email.trim().lowercase() }
            .singleOrNull()
            ?.toUserRecord()
    }

    override suspend fun findUserById(userId: Int): UserRecord? = dbFactory.dbQuery {
        UsersTable
            .selectAll()
            .where { UsersTable.id eq userId }
            .singleOrNull()
            ?.toUserRecord()
    }

    override suspend fun createUserWithProfile(
        email: String,
        passwordHash: String,
        fullName: String,
        defaultCity: String,
        temperatureUnit: String
    ): CreatedUserWithProfile = dbFactory.dbQuery {
        val normalizedEmail = email.trim().lowercase()
        val now = Instant.now()

        val userId = UsersTable.insertAndGetId {
            it[UsersTable.email] = normalizedEmail
            it[UsersTable.passwordHash] = passwordHash
            it[createdAt] = now
        }.value

        UserProfilesTable.insert {
            it[UserProfilesTable.userId] = userId
            it[UserProfilesTable.fullName] = fullName.trim()
            it[UserProfilesTable.bio] = ""
            it[UserProfilesTable.defaultCity] = defaultCity.trim().ifEmpty { "London" }
            it[UserProfilesTable.temperatureUnit] = temperatureUnit.uppercase()
            it[updatedAt] = now
        }

        val user = UserRecord(
            id = userId,
            email = normalizedEmail,
            passwordHash = passwordHash
        )
        val profile = UserProfileDto(
            userId = userId,
            email = normalizedEmail,
            fullName = fullName.trim(),
            bio = "",
            defaultCity = defaultCity.trim().ifEmpty { "London" },
            temperatureUnit = temperatureUnit.uppercase(),
            updatedAt = now.toString()
        )
        CreatedUserWithProfile(user = user, profile = profile)
    }

    private fun ResultRow.toUserRecord() = UserRecord(
        id = this[UsersTable.id].value,
        email = this[UsersTable.email],
        passwordHash = this[UsersTable.passwordHash]
    )
}
