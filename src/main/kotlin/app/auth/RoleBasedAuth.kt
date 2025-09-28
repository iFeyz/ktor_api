package com.iut.sae.app.auth

import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.util.pipeline.*
import com.iut.sae.domain.entities.Role
import io.ktor.http.*

fun Route.requireRole(role: Role, build: Route.() -> Unit): Route {
    val routeWithRole = createChild(object : RouteSelector() {
        override fun evaluate(context: RoutingResolveContext, segmentIndex: Int): RouteSelectorEvaluation {
            return RouteSelectorEvaluation.Constant
        }

        override fun toString(): String = "(role:$role)"
    })

    routeWithRole.intercept(ApplicationCallPipeline.Plugins) {
        val principal = call.principal<UserPrincipal>()

        if (principal == null) {
            call.respond(HttpStatusCode.Unauthorized, mapOf(
                "error" to "Authentication required",
                "message" to "Please provide a valid authentication token"
            ))
            finish()
            return@intercept
        }

        if (!hasPermission(principal.role, role)) {
            call.respond(HttpStatusCode.Forbidden, mapOf(
                "error" to "Insufficient permissions",
                "message" to "You don't have the required role: $role"
            ))
            finish()
            return@intercept
        }
    }

    routeWithRole.build()
    return routeWithRole
}

fun Route.requireAuthentication(build: Route.() -> Unit): Route {
    val authenticatedRoute = createChild(object : RouteSelector() {
        override fun evaluate(context: RoutingResolveContext, segmentIndex: Int): RouteSelectorEvaluation {
            return RouteSelectorEvaluation.Constant
        }

        override fun toString(): String = "(authenticated)"
    })

    authenticatedRoute.intercept(ApplicationCallPipeline.Plugins) {
        val principal = call.principal<UserPrincipal>()

        if (principal == null) {
            call.respond(HttpStatusCode.Unauthorized, mapOf(
                "error" to "Authentication required",
                "message" to "Please provide a valid authentication token"
            ))
            finish()
            return@intercept
        }
    }

    authenticatedRoute.build()
    return authenticatedRoute
}

private fun hasPermission(userRole: Role, requiredRole: Role): Boolean {
    return when (requiredRole) {
        Role.USER -> userRole == Role.USER || userRole == Role.ADMIN
        Role.ADMIN -> userRole == Role.ADMIN
    }
}

suspend fun ApplicationCall.getCurrentUser(): UserPrincipal? {
    return principal<UserPrincipal>()
}

suspend fun ApplicationCall.requireCurrentUser(): UserPrincipal {
    return principal<UserPrincipal>() ?: throw IllegalStateException("User not authenticated")
}
