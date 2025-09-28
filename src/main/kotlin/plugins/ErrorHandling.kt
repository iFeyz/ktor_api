package com.iut.sae.plugins

import io.ktor.server.application.*
import io.ktor.server.plugins.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.http.*
import com.iut.sae.domain.errors.DomainError
import com.iut.sae.domain.errors.HttpErrorMapper
import com.iut.sae.domain.errors.ApiResponse
import com.iut.sae.domain.errors.ErrorFactory
import org.slf4j.LoggerFactory

fun Application.configureErrorHandling() {
    val logger = LoggerFactory.getLogger("ErrorHandling")
    
    install(StatusPages) {

        exception<DomainError> { call, error ->
            val (status, apiError) = HttpErrorMapper.toHttpResponse(error)

            when (error) {
                is DomainError.Internal -> {
                    logger.error("Internal error occurred: ${error.message}", error.cause)
                }
                else -> {
                    logger.info("Business error: ${error.code} - ${error.message} for ${call.request.local.uri}")
                }
            }

            call.respond(
                status,
                ApiResponse<Nothing>(
                    success = false,
                    data = null,
                    error = apiError
                )
            )
        }

        exception<BadRequestException> { call, cause ->
            logger.warn("Bad request to ${call.request.local.uri}: ${cause.message}")
            
            val error = ErrorFactory.validation(
                "body",
                cause.message ?: "Invalid request body"
            )

            val (status, apiError) = HttpErrorMapper.toHttpResponse(error)

            call.respond(
                status,
                ApiResponse<Nothing>(
                    success = false,
                    data = null,
                    error = apiError
                )
            )
        }

        exception<Throwable> { call, cause ->
            logger.error("Unhandled exception for ${call.request.local.uri}: ${cause.message}", cause)

            val error = ErrorFactory.internal(cause = cause)
            val (status, apiError) = HttpErrorMapper.toHttpResponse(error)

            call.respond(
                status,
                ApiResponse<Nothing>(
                    success = false,
                    data = null,
                    error = apiError
                )
            )
        }

        status(HttpStatusCode.NotFound) { call, _ ->
            logger.info("404 - Endpoint not found: ${call.request.local.uri}")
            
            val error = ErrorFactory.notFound("Endpoint", call.request.local.uri)
            val (status, apiError) = HttpErrorMapper.toHttpResponse(error)

            call.respond(
                status,
                ApiResponse<Nothing>(
                    success = false,
                    data = null,
                    error = apiError
                )
            )
        }
    }
}