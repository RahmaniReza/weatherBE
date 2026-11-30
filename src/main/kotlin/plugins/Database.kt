package com.reza.plugins

import com.reza.db.UserProfilesTable
import com.reza.db.UsersTable
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.*
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import org.koin.ktor.ext.inject
import java.net.URI

data class DatabaseConfig(
    val driver: String,
    val url: String,
    val user: String,
    val pass: String,
    val maxPoolSize: Int = 10,
    val transactionIsolation: String = "TRANSACTION_REPEATABLE_READ"
)

class DatabaseFactory(val config: DatabaseConfig) {
    private var dataSource: HikariDataSource? = null
    private var database: Database? = null

    fun init() {
        var finalUrl = config.url
        var finalUser = config.user
        var finalPass = config.pass

        if (finalUrl.startsWith("postgres://") || finalUrl.startsWith("postgresql://")) {
            try {
                val cleanUri = URI(finalUrl.replace("postgres://", "http://").replace("postgresql://", "http://"))
                val userInfo = cleanUri.userInfo
                if (!userInfo.isNullOrBlank() && userInfo.contains(":")) {
                    val parts = userInfo.split(":", limit = 2)
                    finalUser = parts[0]
                    finalPass = parts[1]
                }
                val host = cleanUri.host
                val port = if (cleanUri.port != -1) cleanUri.port else 5432
                val path = cleanUri.path
                val query = if (cleanUri.query != null) "?${cleanUri.query}" else ""
                finalUrl = "jdbc:postgresql://$host:$port$path$query"
            } catch (_: Exception) {
                // Keep original URL if URI parsing fails
            }
        }

        val hikariConfig = HikariConfig().apply {
            driverClassName = config.driver
            jdbcUrl = finalUrl
            username = finalUser
            password = finalPass
            maximumPoolSize = config.maxPoolSize
            isAutoCommit = false
            transactionIsolation = config.transactionIsolation
            validate()
        }

        val ds = HikariDataSource(hikariConfig)
        dataSource = ds
        database = Database.connect(ds)

        transaction(database!!) {
            SchemaUtils.create(UsersTable, UserProfilesTable)
        }
    }

    suspend fun <T> dbQuery(block: suspend () -> T): T {
        val db = database ?: error("Database has not been initialized. Call init() first.")
        return newSuspendedTransaction(Dispatchers.IO, db = db) { block() }
    }

    fun close() {
        dataSource?.close()
    }
}

fun Application.configureDatabase() {
    val databaseFactory: DatabaseFactory by inject()
    databaseFactory.init()

    monitor.subscribe(ApplicationStopped) {
        databaseFactory.close()
    }
}
