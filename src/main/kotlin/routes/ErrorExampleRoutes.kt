package com.iut.sae.routes

import com.iut.sae.domain.errors.DomainError
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*

fun Route.errorExampleRoutes() {
    route("/error-examples") {
        
        get("/not-found") {
            throw DomainError.NotFound("User", "123")
        }
        
        get("/forbidden") {
            throw DomainError.Forbidden("You don't have permission to access this resource")
        }
        
        get("/unauthorized") {
            throw DomainError.Unauthorized("Please login first")
        }
        
        get("/validation") {
            throw DomainError.ValidationFailed(
                listOf(
                    com.iut.sae.domain.errors.FieldError("email", "Invalid email format"),
                    com.iut.sae.domain.errors.FieldError("age", "Must be between 18 and 100")
                )
            )
        }
        
        get("/already-exists") {
            throw DomainError.AlreadyExists("User", "email", "test@example.com")
        }
        
        get("/internal-with-cause") {
            try {
                throw RuntimeException("Database connection failed")
            } catch (e: Exception) {
                throw DomainError.Internal("Failed to process request", e)
            }
        }
        
        get("/unexpected") {
            val list = listOf(1, 2, 3)
            call.respond(list[10]) // This will throw IndexOutOfBoundsException
        }
        
        get("/null-pointer") {
            val nullString: String? = null
            call.respond(nullString!!.length) // This will throw NullPointerException
        }
        
        get("/division-by-zero") {
            val result = 10 / 0 // This will throw ArithmeticException
            call.respond(result)
        }
    }
}