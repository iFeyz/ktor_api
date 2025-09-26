package com.iut.sae.routes
import com.iut.sae.services.HealthService
import io.ktor.server.routing.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.http.*
import com.iut.sae.app.validators.CreateUserValidator
import com.iut.sae.app.middleware.receiveValidated


fun Route.healthRoutes(
    healthService : HealthService,
) {
    route("/health") {
        get {
            val result = healthService.health()
            call.respond(HttpStatusCode.OK, result)
        }


        get("/throws") {
            val results = healthService.throwHealth()
            call.respond(results)
        }



    }


}