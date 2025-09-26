package com.iut.sae.plugins


import io.ktor.server.routing.*
import io.ktor.server.application.*
import com.iut.sae.routes.*
import com.iut.sae.di.ServiceLocator
import io.ktor.server.response.*

fun Application.configureRouting(services: ServiceLocator) {
    routing {

        get("/") {
            call.respondText("Hello World!")
        }

        route("/api/v1") {

            healthRoutes(
                services.healthService
            )
            
            userRoutes(services.userService)
            
            errorExampleRoutes()
        }
    }
}


