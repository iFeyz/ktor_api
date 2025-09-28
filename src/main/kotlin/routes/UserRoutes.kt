package com.iut.sae.routes

import com.iut.sae.app.middleware.receiveValidated
import com.iut.sae.domain.dto.*
import com.iut.sae.domain.errors.ApiResponse
import com.iut.sae.domain.errors.Result
import com.iut.sae.domain.validators.CreateUserValidator
import com.iut.sae.domain.validators.UpdateUserValidator
import com.iut.sae.services.UserService
import com.iut.sae.app.auth.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.userRoutes(userService: UserService) {
    
    // Admin routes - require ADMIN role
    adminRoute("/users") {
        // Get all users - ADMIN only
        get {
            val currentUser = call.requireAuthenticatedUser()
            when (val result = userService.getAllUsers()) {
                is Result.Success -> {
                    call.respond(
                        HttpStatusCode.OK,
                        ApiResponse(
                            success = true,
                            data = UsersListResponseData(
                                users = result.data,
                                requestedBy = currentUser.name
                            )
                        )
                    )
                }
                is Result.Failure -> throw result.error
            }
        }

        // Create user - ADMIN only
        post {
            val currentUser = call.requireAuthenticatedUser()
            val createUserDto = call.receiveValidated(CreateUserValidator())
            
            when (val result = userService.createUser(createUserDto)) {
                is Result.Success -> {
                    call.respond(
                        HttpStatusCode.Created,
                        ApiResponse(
                            success = true,
                            data = UserCreatedResponseData(
                                user = result.data,
                                createdBy = currentUser.name
                            )
                        )
                    )
                }
                is Result.Failure -> throw result.error
            }
        }

        // Update user - ADMIN only
        put("/{id}") {
            val currentUser = call.requireAuthenticatedUser()
            val id = call.parameters["id"]
            if (id == null) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ApiResponse<Nothing>(
                        success = false,
                        error = com.iut.sae.domain.errors.ErrorResponse(
                            code = "INVALID_PARAMETER",
                            message = "User ID must be provided"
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
                            data = UserUpdatedResponseData(
                                user = result.data,
                                updatedBy = currentUser.name
                            )
                        )
                    )
                }
                is Result.Failure -> throw result.error
            }
        }

        // Delete user - ADMIN only
        delete("/{id}") {
            val currentUser = call.requireAuthenticatedUser()
            val id = call.parameters["id"]
            if (id == null) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ApiResponse<Nothing>(
                        success = false,
                        error = com.iut.sae.domain.errors.ErrorResponse(
                            code = "INVALID_PARAMETER",
                            message = "User ID must be provided"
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
                            data = UserDeletedResponseData(
                                message = "User deleted successfully",
                                deletedUserId = id,
                                deletedBy = currentUser.name
                            )
                        )
                    )
                }
                is Result.Failure -> throw result.error
            }
        }
    }
    
    // User routes - require USER role or higher
    userRoute("/users/{id}") {
        // Get user by ID - USER and ADMIN can access
        get {
            val currentUser = call.requireAuthenticatedUser()
            val id = call.parameters["id"]
            if (id == null) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ApiResponse<Nothing>(
                        success = false,
                        error = com.iut.sae.domain.errors.ErrorResponse(
                            code = "INVALID_PARAMETER",
                            message = "User ID must be provided"
                        )
                    )
                )
                return@get
            }

            // Users can only view their own profile, admins can view any profile
            if (currentUser.role.name != "ADMIN" && currentUser.userId != id) {
                call.respond(
                    HttpStatusCode.Forbidden,
                    ApiResponse<Nothing>(
                        success = false,
                        error = com.iut.sae.domain.errors.ErrorResponse(
                            code = "INSUFFICIENT_PERMISSIONS",
                            message = "You can only view your own profile"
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
    }
}