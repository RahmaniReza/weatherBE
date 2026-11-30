package com.reza.db

import org.jetbrains.exposed.dao.id.IntIdTable
import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.javatime.CurrentTimestamp
import org.jetbrains.exposed.sql.javatime.timestamp

object UsersTable : IntIdTable("users") {
    val email = varchar("email", 255).uniqueIndex()
    val passwordHash = varchar("password_hash", 255)
    val createdAt = timestamp("created_at").defaultExpression(CurrentTimestamp)
}

object UserProfilesTable : IntIdTable("user_profiles") {
    val userId = reference("user_id", UsersTable, onDelete = ReferenceOption.CASCADE).uniqueIndex()
    val fullName = varchar("full_name", 120).default("")
    val bio = varchar("bio", 500).default("")
    val defaultCity = varchar("default_city", 120).default("London")
    val temperatureUnit = varchar("temperature_unit", 1).default("C")
    val updatedAt = timestamp("updated_at").defaultExpression(CurrentTimestamp)
}
