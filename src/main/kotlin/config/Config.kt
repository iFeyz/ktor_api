package com.iut.sae.config

import io.ktor.server.application.*

data class ServerConfig(
    val port: Int,
    val host: String,
)

data class JWTConfig(
    val secret: String,
    val issuer: String,
    val audience: String,
    val realm: String,
    val expirationHours: Int
)

data class PasswordConfig(
    val saltRounds: Int,
    val minLength: Int
)

data class OAuthConfig(
    val google: OAuthProvider?,
    val github: OAuthProvider?
)

data class OAuthProvider(
    val clientId: String,
    val clientSecret: String,
    val redirectUrl: String,
)


fun Application.loadServerConfig(): ServerConfig {
    val config = environment.config

    return ServerConfig(
        port = config.property("ktor.deployment.port").getString().toInt(),
        host = config.property("ktor.deployment.host").getString(),
    )
}

// TODO  Add validator for better security
// TODO Move JWT Config in .env
object AuthConfig {

    val jwt = JWTConfig(
        secret = System.getenv("JWT_SECRET") ?: "secret",
        issuer = "iut.sae.app.auth",
        audience = "iut.sae.app.auth.jwt",
        realm = "iut.sae.app.auth.jwt",
        expirationHours = 24
    )

    val oauth = OAuthConfig(
        google = if (System.getenv("GOOGLE_CLIENT_ID").isNullOrEmpty()) null else OAuthProvider(
            clientId = System.getenv("GOOGLE_CLIENT_ID")!!,
            clientSecret = System.getenv("GOOGLE_CLIENT_SECRET")!!,
            redirectUrl = System.getenv("GOOGLE_REDIRECT_URL") ?: "http://localhost:8080/auth/google/callback"
        ),
        github = if (System.getenv("GITHUB_CLIENT_ID").isNullOrEmpty()) null else OAuthProvider(
            clientId = System.getenv("GITHUB_CLIENT_ID")!!,
            clientSecret = System.getenv("GITHUB_CLIENT_SECRET")!!,
            redirectUrl = System.getenv("GITHUB_REDIRECT_URL") ?: "http://localhost:8080/auth/github/callback"
        )
    )

    val password = PasswordConfig(
        saltRounds = 12,
        minLength = 8
    )


}
