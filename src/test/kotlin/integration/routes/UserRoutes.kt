package com.iut.sae.integration.routes

import com.iut.sae.di.ServiceLocator
import com.iut.sae.plugins.configureErrorHandling
import com.iut.sae.plugins.configureRouting
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.testing.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue


class UserRoutesTest {

    @Test
    fun `POST user should create user and return 201`() = testApplication {
        application {
            val services = ServiceLocator()
            configureRouting(services)
        }

        val response = client.post("/api/v1/users") {
            contentType(ContentType.Application.Json)
            setBody("""
                {
                    "name": "Integration Test User",
                    "email": "integration@test.com",
                    "age": 25
                }
            """.trimIndent())
        }

        assertEquals(HttpStatusCode.Created, response.status)

        val responseBody =
        Json.parseToJsonElement(response.bodyAsText()).jsonObject
        assertTrue(responseBody["success"]?.jsonPrimitive?.boolean ?: false)

        val data = responseBody["data"]?.jsonObject
        assertEquals("Integration Test User",
        data?.get("name")?.jsonPrimitive?.content)
        assertEquals("integration@test.com",
        data?.get("email")?.jsonPrimitive?.content)
    }

    fun `POST user should return 400 when validation fails`() = testApplication {
        application {
            val services = ServiceLocator()
            configureRouting(services)
        }

        val response = client.post("/api/v1/users") {
            contentType(ContentType.Application.Json)
            setBody("""
                {
                    "name": "A",
                    "email": "invalid",
                    "age": 15
                }
            """.trimIndent())
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)

        val responseBody =
        Json.parseToJsonElement(response.bodyAsText()).jsonObject
        assertEquals(false, responseBody["success"]?.jsonPrimitive?.boolean)

        val error = responseBody["error"]?.jsonObject
        assertEquals("VALIDATION_FAILED", error?.get("code")?.jsonPrimitive?.content)
        
    }
}