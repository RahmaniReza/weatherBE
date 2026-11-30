package com.reza.security

import com.auth0.jwt.JWT
import com.auth0.jwt.JWTVerifier
import com.auth0.jwt.algorithms.Algorithm
import org.mindrot.jbcrypt.BCrypt
import java.util.Date

interface JwtService {
    fun generateToken(userId: Int, email: String): String
    fun makeVerifier(): JWTVerifier
    fun hashPassword(password: String): String
    fun verifyPassword(password: String, hash: String): Boolean
}

class JwtServiceImpl(
    secret: String,
    private val issuer: String,
    private val audience: String,
    private val validityInMs: Long = 3_600_000L * 24 * 7 // 7 days
) : JwtService {

    private val algorithm: Algorithm = Algorithm.HMAC256(secret)

    override fun generateToken(userId: Int, email: String): String {
        return JWT.create()
            .withIssuer(issuer)
            .withAudience(audience)
            .withClaim("userId", userId)
            .withClaim("email", email)
            .withExpiresAt(Date(System.currentTimeMillis() + validityInMs))
            .sign(algorithm)
    }

    override fun makeVerifier(): JWTVerifier = JWT.require(algorithm)
        .withIssuer(issuer)
        .withAudience(audience)
        .build()

    override fun hashPassword(password: String): String =
        BCrypt.hashpw(password, BCrypt.gensalt(12))

    override fun verifyPassword(password: String, hash: String): Boolean =
        BCrypt.checkpw(password, hash)
}
