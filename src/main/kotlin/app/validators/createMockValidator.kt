package com.iut.sae.app.validators

import com.iut.sae.app.middleware.Validator
import com.iut.sae.domain.errors.*
import kotlinx.serialization.Serializable

@Serializable
data class CreateMockDto(
    val name: String,
    val email: String,
    val age: Int
)

class CreateUserValidator : Validator<CreateMockDto> {
    override fun validate(data: CreateMockDto): Result<CreateMockDto> {
        val errors = mutableListOf<FieldError>()

        if (!data.email.contains("@") || !data.email.contains(".")) {
            errors.add(FieldError("email", "Invalid email format"))
        }

        if (data.age < 18 || data.age > 100) {
            errors.add(FieldError("age", "Must be between 18 and 100"))
        }

        if (data.name.length < 3) {
            errors.add(FieldError("name", "Must be at least 3 characters long"))
        }

        return if (errors.isEmpty()) {
            Result.Success(data)
        } else {
            Result.Failure(ErrorFactory.validation(*errors.toTypedArray()))
        }
    }
}