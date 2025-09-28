package com.iut.sae.app.auth

import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*
import com.iut.sae.domain.entities.Role
import com.iut.sae.domain.errors.ApiResponse
import com.iut.sae.domain.errors.ErrorResponse

/**
 * DSL for creating authenticated routes with automatic permission checking
 */
class AuthRouteBuilder {
    var requiredRole: Role? = null
    var isPublic: Boolean = false
    var requireAuth: Boolean = true
}

/**
 * Extension function to create routes with automatic authentication and role checking
 */
fun Route.authRoute(path: String, configure: AuthRouteBuilder.() -> Unit = {}, handler: Route.() -> Unit) {
    val config = AuthRouteBuilder().apply(configure)
    
    if (config.isPublic) {
        // Public route - no authentication required
        route(path) {
            handler()
        }
    } else if (config.requireAuth) {
        // Protected route - requires authentication
        authenticate("auth-jwt") {
            route(path) {
                // Add role-based permission checking middleware
                if (config.requiredRole != null) {
                    intercept(ApplicationCallPipeline.Call) {
                        val user = call.principal<UserPrincipal>()
                        
                        if (user == null) {
                            call.respond(
                                HttpStatusCode.Unauthorized,
                                ApiResponse<Nothing>(
                                    success = false,
                                    error = ErrorResponse(
                                        code = "AUTHENTICATION_REQUIRED",
                                        message = "Please provide a valid authentication token"
                                    )
                                )
                            )
                            finish()
                            return@intercept
                        }
                        
                        if (!hasRolePermission(user.role, config.requiredRole!!)) {
                            call.respond(
                                HttpStatusCode.Forbidden,
                                ApiResponse<Nothing>(
                                    success = false,
                                    error = ErrorResponse(
                                        code = "INSUFFICIENT_PERMISSIONS",
                                        message = "You don't have the required role: ${config.requiredRole}"
                                    )
                                )
                            )
                            finish()
                            return@intercept
                        }
                    }
                }
                
                handler()
            }
        }
    }
}

/**
 * Convenient extension functions for common patterns
 */
fun Route.publicRoute(path: String, handler: Route.() -> Unit) {
    authRoute(path, { isPublic = true }, handler)
}

fun Route.userRoute(path: String, handler: Route.() -> Unit) {
    authRoute(path, { requiredRole = Role.USER }, handler)
}

fun Route.adminRoute(path: String, handler: Route.() -> Unit) {
    authRoute(path, { requiredRole = Role.ADMIN }, handler)
}

fun Route.protectedRoute(path: String, handler: Route.() -> Unit) {
    authRoute(path, { requireAuth = true }, handler)
}

/**
 * Enhanced permission checking with role hierarchy
 */
private fun hasRolePermission(userRole: Role, requiredRole: Role): Boolean {
    return when (requiredRole) {
        Role.USER -> userRole == Role.USER || userRole == Role.ADMIN
        Role.ADMIN -> userRole == Role.ADMIN
    }
}

/**
 * Extension function to get current authenticated user
 */
suspend fun ApplicationCall.getAuthenticatedUser(): UserPrincipal? {
    return principal<UserPrincipal>()
}

/**
 * Extension function to require authenticated user (throws if not authenticated)
 */
suspend fun ApplicationCall.requireAuthenticatedUser(): UserPrincipal {
    return principal<UserPrincipal>() ?: throw IllegalStateException("User not authenticated")
}