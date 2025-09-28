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
import com.iut.sae.plugins.configureAuthentication
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*




fun main(args: Array<String>) {
    // Check for --no-database argument
    val useInMemoryDb = args.contains("--no-database")
    
    if (useInMemoryDb) {
        println("Starting with in-memory H2 database (temporary, will reset on restart)")
    } else {
        println("Starting with PostgreSQL database")
    }

    val config = ApplicationConfig("application.yaml")

    val serverConfig = ServerConfig(
        port = config.property("ktor.deployment.port").getString().toInt(),
        host = config.property("ktor.deployment.host").getString(),
    )

    embeddedServer(
        Netty,
        port = serverConfig.port,
        host = serverConfig.host,
        module = { module(useInMemoryDb) }
    ).start(wait = true)
}


fun Application.module(useInMemoryDb: Boolean = false) {

    val services = ServiceLocator(useInMemoryDb)
    configureErrorHandling()
    configureAuthentication()
    configureOpenAPI()

    install(ContentNegotiation) {
        json()
    }

    configureRouting(services)

}