package com.iut.sae.domain.validators

import com.iut.sae.app.middleware.Validator
import com.iut.sae.domain.dto.CreateUserDto
import com.iut.sae.domain.dto.UpdateUserDto
import com.iut.sae.domain.errors.*

class CreateUserValidator : Validator<CreateUserDto> {
    override fun validate(data: CreateUserDto): Result<CreateUserDto> {
        val errors = mutableListOf<FieldError>()

        // Name validation
        if (data.name.isBlank()) {
            errors.add(FieldError("name", "Name is required"))
        } else if (data.name.length < 2) {
            errors.add(FieldError("name", "Name must be at least 2 characters"))
        } else if (data.name.length > 100) {
            errors.add(FieldError("name", "Name must not exceed 100 characters"))
        }

        // Email validation
        if (data.email.isBlank()) {
            errors.add(FieldError("email", "Email is required"))
        } else if (!isValidEmail(data.email)) {
            errors.add(FieldError("email", "Invalid email format"))
        }

        // Age validation
        if (data.age < 18) {
            errors.add(FieldError("age", "Age must be at least 18"))
        } else if (data.age > 120) {
            errors.add(FieldError("age", "Age must not exceed 120"))
        }

        return if (errors.isEmpty()) {
            Result.Success(data)
        } else {
            Result.Failure(ErrorFactory.validation(*errors.toTypedArray()))
        }
    }

    private fun isValidEmail(email: String): Boolean {
        return email.contains("@") && 
               email.contains(".") && 
               email.indexOf("@") < email.lastIndexOf(".") &&
               email.indexOf("@") > 0 &&
               email.lastIndexOf(".") < email.length - 1
    }
}

class UpdateUserValidator : Validator<UpdateUserDto> {
    override fun validate(data: UpdateUserDto): Result<UpdateUserDto> {
        val errors = mutableListOf<FieldError>()

        // Name validation (optional)
        data.name?.let { name ->
            when {
                name.isBlank() -> errors.add(FieldError("name", "Name cannot be empty"))
                name.length < 2 -> errors.add(FieldError("name", "Name must be at least 2 characters"))
                name.length > 100 -> errors.add(FieldError("name", "Name must not exceed 100 characters"))
                else -> { /* Valid name */ }
            }
        }

        // Email validation (optional)
        data.email?.let { email ->
            when {
                email.isBlank() -> errors.add(FieldError("email", "Email cannot be empty"))
                !isValidEmail(email) -> errors.add(FieldError("email", "Invalid email format"))
                else -> { /* Valid email */ }
            }
        }

        // Age validation (optional)
        data.age?.let { age ->
            when {
                age < 18 -> errors.add(FieldError("age", "Age must be at least 18"))
                age > 120 -> errors.add(FieldError("age", "Age must not exceed 120"))
                else -> { /* Valid age */ }
            }
        }

        return if (errors.isEmpty()) {
            Result.Success(data)
        } else {
            Result.Failure(ErrorFactory.validation(*errors.toTypedArray()))
        }
    }

    private fun isValidEmail(email: String): Boolean {
        return email.contains("@") && 
               email.contains(".") && 
               email.indexOf("@") < email.lastIndexOf(".") &&
               email.indexOf("@") > 0 &&
               email.lastIndexOf(".") < email.length - 1
    }
}