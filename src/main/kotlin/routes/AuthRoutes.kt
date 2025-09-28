package com.iut.sae.routes

import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*
import com.iut.sae.app.auth.*
import com.iut.sae.domain.dto.*
import com.iut.sae.domain.validators.*
import com.iut.sae.services.AuthUserService
import com.iut.sae.app.middleware.receiveValidated
import com.iut.sae.domain.errors.Result
import com.iut.sae.domain.errors.ApiResponse
import com.iut.sae.domain.errors.ErrorResponse

fun Route.authRoutes(authUserService: AuthUserService) {
    val jwtService = JWTService()
    
    route("/auth") {
        publicRoute("/register") {
            post {
                val request = call.receiveValidated(RegisterValidator())
                
                when (val result = authUserService.createEmailUser(request.email, request.password, request.name)) {
                    is Result.Success -> {
                        val user = result.data
                        val token = jwtService.generateToken(user.id, user.email, user.name, user.role)
                        call.respond(HttpStatusCode.Created, ApiResponse(
                            success = true,
                            data = AuthResponse(
                                token = token,
                                user = UserResponse(
                                    id = user.id,
                                    email = user.email,
                                    name = user.name,
                                    role = user.role.name,
                                    authProvider = user.authProvider.name
                                )
                            )
                        ))
                    }
                    is Result.Failure -> {
                        call.respond(HttpStatusCode.BadRequest, ApiResponse<Nothing>(
                            success = false,
                            error = ErrorResponse(
                                code = "REGISTRATION_FAILED",
                                message = result.error.message
                            )
                        ))
                    }
                }
            }
        }
        
        publicRoute("/login") {
            post {
                val request = call.receiveValidated(LoginValidator())
                
                val user = authUserService.authenticateEmailUser(request.email, request.password)
                if (user != null) {
                    val token = jwtService.generateToken(user.id, user.email, user.name, user.role)
                    call.respond(ApiResponse(
                        success = true,
                        data = AuthResponse(
                            token = token,
                            user = UserResponse(
                                id = user.id,
                                email = user.email,
                                name = user.name,
                                role = user.role.name,
                                authProvider = user.authProvider.name
                            )
                        )
                    ))
                } else {
                    call.respond(HttpStatusCode.Unauthorized, ApiResponse<Nothing>(
                        success = false,
                        error = ErrorResponse(
                            code = "INVALID_CREDENTIALS",
                            message = "Invalid email or password"
                        )
                    ))
                }
            }
        }
        
        // Protected route - requires authentication
        protectedRoute("/me") {
            get {
                val user = call.requireAuthenticatedUser()
                call.respond(ApiResponse(
                    success = true,
                    data = mapOf(
                        "user" to UserResponse(
                            id = user.userId,
                            email = user.email,
                            name = user.name,
                            role = user.role.name,
                            authProvider = "EMAIL"
                        )
                    )
                ))
            }
        }
        
        protectedRoute("/refresh-token") {
            post {
                val currentUser = call.requireAuthenticatedUser()
                
                when (val result = authUserService.getUserById(currentUser.userId)) {
                    is Result.Success -> {
                        val freshUser = result.data
                        if (freshUser != null) {
                            // Generate new token with updated role
                            val newToken = jwtService.generateToken(
                                freshUser.id, 
                                freshUser.email, 
                                freshUser.name, 
                                freshUser.role
                            )
                            call.respond(ApiResponse(
                                success = true,
                                data = AuthResponse(
                                    token = newToken,
                                    user = UserResponse(
                                        id = freshUser.id,
                                        email = freshUser.email,
                                        name = freshUser.name,
                                        role = freshUser.role.name,
                                        authProvider = freshUser.authProvider.name
                                    )
                                )
                            ))
                        } else {
                            call.respond(HttpStatusCode.NotFound, ApiResponse<Nothing>(
                                success = false,
                                error = ErrorResponse(
                                    code = "USER_NOT_FOUND",
                                    message = "User not found"
                                )
                            ))
                        }
                    }
                    is Result.Failure -> {
                        call.respond(HttpStatusCode.InternalServerError, ApiResponse<Nothing>(
                            success = false,
                            error = ErrorResponse(
                                code = "INTERNAL_ERROR",
                                message = "Failed to refresh token"
                            )
                        ))
                    }
                }
            }
        }
    }
}