package com.iut.sae.services

import java.sql.DriverManager.println
import kotlinx.serialization.Serializable
import com.iut.sae.domain.errors.*

@Serializable
data class HealthStatus(
    val status: String,
    val timestamp: Long = System.currentTimeMillis(),
)


class HealthService {

    fun health() : HealthStatus {
        println("Get")
        return HealthStatus(status = "Ok")
    }

    fun throwHealth() : Result<Int> {
        return ErrorFactory.forbidden("Cannot access other user's data").asFailure()
    }
}