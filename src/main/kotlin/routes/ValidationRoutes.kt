package com.iut.sae.routes

import com.iut.sae.domain.errors.DomainError
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*
import com.iut.sae.app.validators.CreateUserValidator
import com.iut.sae.app.middleware.receiveValidated


fun Route.validationRoutes() {
    
    route("/validation") {
        post{
            val data = call.receiveValidated(CreateUserValidator())
            call.respond(HttpStatusCode.OK, data)
        }
    }
    
}