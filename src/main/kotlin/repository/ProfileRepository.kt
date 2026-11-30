package com.reza.repository

import com.reza.db.UserProfilesTable
import com.reza.db.UsersTable
import com.reza.models.UpdateProfileRequest
import com.reza.models.UserProfileDto
import com.reza.plugins.DatabaseFactory
import org.jetbrains.exposed.sql.JoinType
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.update
import java.time.Instant

interface ProfileRepository {
    suspend fun getProfileByUserId(userId: Int): UserProfileDto?
    suspend fun updateProfile(userId: Int, request: UpdateProfileRequest): UserProfileDto?
}

class ExposedProfileRepository(
    private val dbFactory: DatabaseFactory
) : ProfileRepository {

    override suspend fun getProfileByUserId(userId: Int): UserProfileDto? = dbFactory.dbQuery {
        queryProfileRow(userId)?.toProfileDto()
    }

    override suspend fun updateProfile(userId: Int, request: UpdateProfileRequest): UserProfileDto? = dbFactory.dbQuery {
        val existing = queryProfileRow(userId) ?: return@dbQuery null
        val now = Instant.now()

        UserProfilesTable.update({ UserProfilesTable.userId eq userId }) {
            request.fullName?.let { value -> it[fullName] = value.trim() }
            request.bio?.let { value -> it[bio] = value.trim() }
            request.defaultCity?.let { value -> it[defaultCity] = value.trim() }
            request.temperatureUnit?.let { value -> it[temperatureUnit] = value.trim().uppercase() }
            it[updatedAt] = now
        }

        queryProfileRow(userId)?.toProfileDto() ?: existing.toProfileDto()
    }

    private fun queryProfileRow(userId: Int): ResultRow? {
        return UserProfilesTable
            .join(UsersTable, JoinType.INNER, UserProfilesTable.userId, UsersTable.id)
            .selectAll()
            .where { UserProfilesTable.userId eq userId }
            .singleOrNull()
    }

    private fun ResultRow.toProfileDto() = UserProfileDto(
        userId = this[UsersTable.id].value,
        email = this[UsersTable.email],
        fullName = this[UserProfilesTable.fullName],
        bio = this[UserProfilesTable.bio],
        defaultCity = this[UserProfilesTable.defaultCity],
        temperatureUnit = this[UserProfilesTable.temperatureUnit],
        updatedAt = this[UserProfilesTable.updatedAt].toString()
    )
}
