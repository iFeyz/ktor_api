package com.iut.sae.domain.errors

object ErrorFactory {
    // Resource errors
    fun notFound(resource: String, id: Any? = null) =
        DomainError.NotFound(resource, id)

    // Validation errors
    fun validation(vararg errors: FieldError) =
        DomainError.ValidationFailed(errors.toList())

    fun validation(field: String, message: String, value: String? = null) =
        DomainError.ValidationFailed(listOf(FieldError(field, message, value)))

    // Business errors
    fun alreadyExists(resource: String, field: String, value: Any) =
        DomainError.AlreadyExists(resource, field, value)

    // Auth errors
    fun unauthorized(message: String = "Authentication required") =
        DomainError.Unauthorized(message)

    fun forbidden(message: String = "Access denied") =
        DomainError.Forbidden(message)

    // System errors
    fun internal(message: String? = null, cause: Throwable? = null) =
        DomainError.Internal(
            message = message ?: "An internal error occurred",
            cause = cause
        )
}