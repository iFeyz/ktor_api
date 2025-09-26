package com.iut.sae.config

import io.ktor.server.application.*
import io.ktor.server.config.*

data class ServerConfig(
    val port: Int,
    val host: String,
)

fun Application.loadServerConfig(): ServerConfig {
    val config = environment.config

    return ServerConfig(
        port = config.property("ktor.deployment.port").getString().toInt(),
        host = config.property("ktor.deployment.host").getString(),
    )
}