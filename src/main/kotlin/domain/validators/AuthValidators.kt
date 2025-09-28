package com.iut.sae.domain.validators

import com.iut.sae.app.middleware.Validator
import com.iut.sae.domain.dto.LoginRequest
import com.iut.sae.domain.dto.RegisterRequest
import com.iut.sae.domain.errors.DomainError
import com.iut.sae.domain.errors.FieldError
import com.iut.sae.domain.errors.Result

class LoginValidator : Validator<LoginRequest> {
    override fun validate(data: LoginRequest): Result<LoginRequest> {
        val errors = mutableListOf<FieldError>()

        if (data.email.isBlank()) {
            errors.add(FieldError("email", data.email))
        } else if (!isValidEmail(data.email)) {
            errors.add(FieldError("email", data.email))
        }

        if (data.password.isBlank()) {
            errors.add(FieldError("password", data.password))
        }

        return if (errors.isEmpty()) {
            Result.Success(data)
        } else {
            Result.Failure(DomainError.ValidationFailed(errors.toList()))
        }
    }

    private fun isValidEmail(email: String): Boolean {
        return email.contains("@") && email.contains(".")
    }
}

class RegisterValidator : Validator<RegisterRequest> {
    override fun validate(data: RegisterRequest): Result<RegisterRequest> {
        val errors = mutableListOf<FieldError>()

        if (data.email.isBlank()) {
            errors.add(FieldError("email", data.email))
        } else if (!isValidEmail(data.email)) {
            errors.add(FieldError("email", data.email))
        }

        if (data.password.isBlank()) {
            errors.add(FieldError("password", data.password))
        } else if (data.password.length < 8) {
            errors.add(FieldError("password", data.password))
        } else if (!hasValidPasswordComplexity(data.password)) {
            errors.add(FieldError("password", data.password))
        }

        if (data.name.isBlank()) {
            errors.add(FieldError("name", data.name))
        } else if (data.name.length < 2) {
            errors.add(FieldError("name", data.name))
        }

        return if (errors.isEmpty()) {
            Result.Success(data)
        } else {
            Result.Failure(DomainError.ValidationFailed(errors.toList()))
        }
    }

    private fun isValidEmail(email: String): Boolean {
        return email.matches(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
    }

    private fun hasValidPasswordComplexity(password: String): Boolean {
        return password.any { it.isUpperCase() } &&
                password.any { it.isLowerCase() } &&
                password.any { it.isDigit() } &&
                password.any { "!@#$%^&*()_+-=[]{}|;:,.<>?".contains(it) }
    }
}