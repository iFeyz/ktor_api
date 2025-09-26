package com.iut.sae.domain.errors


import io.ktor.http.*
import com.iut.sae.domain.errors.DomainError
import com.iut.sae.domain.errors.ApiResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement

object HttpErrorMapper {
    fun toHttpResponse(error: DomainError): Pair<HttpStatusCode, ErrorResponse> {
        val statusCode = when (error) {
            is DomainError.NotFound -> HttpStatusCode.NotFound
            is DomainError.ValidationFailed -> HttpStatusCode.BadRequest
            is DomainError.AlreadyExists -> HttpStatusCode.Conflict
            is DomainError.Unauthorized -> HttpStatusCode.Unauthorized
            is DomainError.Forbidden -> HttpStatusCode.Forbidden
            is DomainError.Internal -> HttpStatusCode.InternalServerError
        }

        val apiError = ErrorResponse(
            code = error.code,
            message = error.message,
            details = when (error) {
                is DomainError.ValidationFailed -> Json.encodeToJsonElement(mapOf("errors" to error.errors))
                else -> error.details?.let { 
                    try {
                        Json.encodeToJsonElement(it)
                    } catch (e: Exception) {
                        null // Skip details if serialization fails
                    }
                }
            }
        )

        return statusCode to apiError
    }
}