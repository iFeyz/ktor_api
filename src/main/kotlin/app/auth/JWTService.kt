package com.iut.sae.app.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.auth0.jwt.interfaces.JWTVerifier
import com.iut.sae.domain.entities.Role
import com.iut.sae.config.*
import java.util.*

class JWTService {
    private val algorithm = Algorithm.HMAC256(AuthConfig.jwt.secret)

    val verifier: JWTVerifier = JWT
        .require(algorithm)
        .withIssuer(AuthConfig.jwt.issuer)
        .withAudience(AuthConfig.jwt.audience)
        .build()

    fun generateToken(userId: String, email: String, name: String, role: Role): String {
        return JWT.create()
            .withIssuer(AuthConfig.jwt.issuer)
            .withAudience(AuthConfig.jwt.audience)
            .withSubject(userId)
            .withClaim("email", email)
            .withClaim("name", name)
            .withClaim("role", role.name)
            .withExpiresAt(Date(System.currentTimeMillis() + AuthConfig.jwt.expirationHours * 60 * 60 * 1000))
            .withIssuedAt(Date())
            .sign(algorithm)
    }

    fun validateToken(token: String): UserPrincipal? {
        return try {
            val decodedJWT = verifier.verify(token)
            UserPrincipal(
                userId = decodedJWT.subject,
                email = decodedJWT.getClaim("email").asString(),
                name = decodedJWT.getClaim("name").asString(),
                role = Role.valueOf(decodedJWT.getClaim("role").asString())
            )
        } catch (e: Exception) {
            null
        }
    }

}