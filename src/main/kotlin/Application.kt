package com.iut.sae



import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import com.iut.sae.config.ServerConfig
import com.iut.sae.di.ServiceLocator
import io.ktor.server.config.*
import io.ktor.server.routing.*
import com.iut.sae.plugins.configureRouting
import com.iut.sae.plugins.configureErrorHandling
import com.iut.sae.plugins.configureOpenAPI
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*




fun main(args: Array<String>) {

    val config = ApplicationConfig("application.yaml")

    val serverConfig = ServerConfig(
        port = config.property("ktor.deployment.port").getString().toInt(),
        host = config.property("ktor.deployment.host").getString(),
    )

    embeddedServer(
        Netty,
        port = serverConfig.port,
        host = serverConfig.host,
        module = Application::module
    ).start(wait = true)
}


fun Application.module() {

    val services = ServiceLocator()
    configureErrorHandling()
    configureOpenAPI()

    install(ContentNegotiation) {
        json()
    }

    configureRouting(services)





    // configureSerialization()
   // configureDatabases()
   // configureRouting()
}