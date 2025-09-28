package com.iut.sae.app.auth


import io.ktor.server.auth.*
import com.iut.sae.domain.entities.Role


data class UserPrincipal(
    val userId: String,
    val email: String,
    val name: String,
    val role: Role
) : Principal