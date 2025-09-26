package com.iut.sae.app.middleware

import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import io.ktor.util.pipeline.*
import com.iut.sae.domain.errors.*

interface Validator<T> {
    fun validate(data: T): Result<T>
}

suspend inline fun <reified T : Any> ApplicationCall.receiveValidated(
    validator: Validator<T>
) : T {
    val data = receive<T>()

    return when (val result = validator.validate(data)) {
        is Result.Success -> result.data
        is Result.Failure -> throw result.error
    }
}

inline fun <reified T : Any> Route.validated(
    validator: Validator<T>,
    crossinline handler: suspend PipelineContext<Unit, ApplicationCall>.(T) -> Unit
) {
    handle {
        val data = call.receive<T>()
        
        when (val result = validator.validate(data)) {
            is Result.Success -> handler(result.data)
            is Result.Failure -> throw result.error
        }
    }
}