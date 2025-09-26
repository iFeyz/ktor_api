package com.iut.sae.routes

import com.iut.sae.app.middleware.receiveValidated
import com.iut.sae.domain.dto.CreateUserDto
import com.iut.sae.domain.dto.UpdateUserDto
import com.iut.sae.domain.errors.ApiResponse
import com.iut.sae.domain.errors.Result
import com.iut.sae.domain.validators.CreateUserValidator
import com.iut.sae.domain.validators.UpdateUserValidator
import com.iut.sae.services.UserService
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.userRoutes(userService: UserService) {
    route("/users") {
        
        get {
            when (val result = userService.getAllUsers()) {
                is Result.Success -> {
                    call.respond(
                        HttpStatusCode.OK,
                        ApiResponse(
                            success = true,
                            data = result.data
                        )
                    )
                }
                is Result.Failure -> throw result.error
            }
        }

        get("/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
            if (id == null) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ApiResponse<Nothing>(
                        success = false,
                        error = com.iut.sae.domain.errors.ErrorResponse(
                            code = "INVALID_PARAMETER",
                            message = "User ID must be a valid number"
                        )
                    )
                )
                return@get
            }

            when (val result = userService.getUserById(id)) {
                is Result.Success -> {
                    call.respond(
                        HttpStatusCode.OK,
                        ApiResponse(
                            success = true,
                            data = result.data
                        )
                    )
                }
                is Result.Failure -> throw result.error
            }
        }

        post {
            val createUserDto = call.receiveValidated(CreateUserValidator())
            
            when (val result = userService.createUser(createUserDto)) {
                is Result.Success -> {
                    call.respond(
                        HttpStatusCode.Created,
                        ApiResponse(
                            success = true,
                            data = result.data
                        )
                    )
                }
                is Result.Failure -> throw result.error
            }
        }

        put("/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
            if (id == null) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ApiResponse<Nothing>(
                        success = false,
                        error = com.iut.sae.domain.errors.ErrorResponse(
                            code = "INVALID_PARAMETER",
                            message = "User ID must be a valid number"
                        )
                    )
                )
                return@put
            }

            val updateUserDto = call.receiveValidated(UpdateUserValidator())
            
            when (val result = userService.updateUser(id, updateUserDto)) {
                is Result.Success -> {
                    call.respond(
                        HttpStatusCode.OK,
                        ApiResponse(
                            success = true,
                            data = result.data
                        )
                    )
                }
                is Result.Failure -> throw result.error
            }
        }

        delete("/{id}") {
            val id = call.parameters["id"]?.toLongOrNull()
            if (id == null) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ApiResponse<Nothing>(
                        success = false,
                        error = com.iut.sae.domain.errors.ErrorResponse(
                            code = "INVALID_PARAMETER",
                            message = "User ID must be a valid number"
                        )
                    )
                )
                return@delete
            }

            when (val result = userService.deleteUser(id)) {
                is Result.Success -> {
                    call.respond(
                        HttpStatusCode.OK,
                        ApiResponse(
                            success = true,
                            data = mapOf("message" to "User deleted successfully")
                        )
                    )
                }
                is Result.Failure -> throw result.error
            }
        }
    }
}