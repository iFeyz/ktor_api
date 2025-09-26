package com.iut.sae.domain.errors

import kotlinx.serialization.Serializable

sealed class DomainError(
    val code: String,
    override val message: String,
    open val details: Map<String, Any>? = null
) : Exception(message) {
    data class NotFound(
        val resource: String,
        val id: Any? = null
    ) : DomainError(
        "NOT_FOUND",
        "Resource '$resource' ${id?.let { "with id '$it'" } ?: ""} not found"
    )

    data class ValidationFailed(
        val errors: List<FieldError>
    ) : DomainError(
        "VALIDATION_FAILED",
        "Validation failed"
    )

    data class AlreadyExists(
        val resource: String,
        val field: String,
        val value: Any
    ) : DomainError(
        "ALREADY_EXISTS",
        "$resource with $field '$value' already exists",
        mapOf(field to value)
    )

    data class Unauthorized(
        override val message: String = "Authentication required"
    ) : DomainError("UNAUTHORIZED", message)

    data class Forbidden(
        override val message: String = "Access denied"
    ) : DomainError("FORBIDDEN", message)

    data class Internal(
        override val message: String = "An internal error occurred",
        override val cause: Throwable? = null
    ) : DomainError("INTERNAL_ERROR", message)
}

@Serializable
data class FieldError(
    val field: String,
    val message: String,
    val value: String? = null
)