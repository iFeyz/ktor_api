package com.iut.sae.plugins

import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.response.*
import com.iut.sae.app.auth.*
import com.iut.sae.domain.errors.ApiResponse
import com.iut.sae.domain.errors.ErrorResponse
import com.iut.sae.config.AuthConfig

fun Application.configureAuthentication() {
    val jwtService = JWTService()
    
    install(Authentication) {
        jwt("auth-jwt") {
            realm = AuthConfig.jwt.realm
            verifier(jwtService.verifier)
            validate { credential ->
                try {
                    val userId = credential.payload.subject
                    val email = credential.payload.getClaim("email").asString()
                    val name = credential.payload.getClaim("name").asString()
                    val role = com.iut.sae.domain.entities.Role.valueOf(credential.payload.getClaim("role").asString())
                    
                    UserPrincipal(
                        userId = userId,
                        email = email,
                        name = name,
                        role = role
                    )
                } catch (e: Exception) {
                    null
                }
            }
            challenge { defaultScheme, realm ->
                call.respond(
                    io.ktor.http.HttpStatusCode.Unauthorized,
                    ApiResponse<Nothing>(
                        success = false,
                        error = ErrorResponse(
                            code = "AUTHENTICATION_REQUIRED",
                            message = "Please provide a valid authentication token"
                        )
                    )
                )
            }
        }
    }
}