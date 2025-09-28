package com.iut.sae.app.auth

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.iut.sae.domain.dto.OAuthUserInfo
import com.iut.sae.config.AuthConfig

@Serializable
data class OAuthTokenResponse(
    val access_token: String,
    val token_type: String,
    val scope: String? = null
)

@Serializable
data class GoogleUserInfo(
    val id: String,
    val email: String,
    val name: String,
    val picture: String? = null,
    val verified_email: Boolean = false
)

@Serializable
data class GitHubUserInfo(
    val id: Long,
    val login: String,
    val name: String?,
    val email: String?
)

@Serializable
data class GitHubEmail(
    val email: String,
    val primary: Boolean,
    val verified: Boolean
)

class OAuthService {
    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    suspend fun exchangeCodeForToken(code: String, provider: String): String? {
        val config = when (provider) {
            "google" -> AuthConfig.oauth.google
            "github" -> AuthConfig.oauth.github
            else -> return null
        } ?: return null

        return try {
            val response: OAuthTokenResponse = client.submitForm(
                url = getTokenUrl(provider),
                formParameters = parameters {
                    append("client_id", config.clientId)
                    append("client_secret", config.clientSecret)
                    append("code", code)
                    append("redirect_uri", config.redirectUrl)
                    if (provider == "github") append("grant_type", "authorization_code")
                }
            ) {
                headers {
                    append(HttpHeaders.Accept, "application/json")
                }
            }.body()

            response.access_token
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getUserInfo(accessToken: String, provider: String): OAuthUserInfo? {
        return try {
            when (provider) {
                "google" -> getGoogleUserInfo(accessToken)
                "github" -> getGitHubUserInfo(accessToken)
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun getGoogleUserInfo(accessToken: String): OAuthUserInfo {
        val userInfo: GoogleUserInfo = client.get("https://www.googleapis.com/oauth2/v2/userinfo") {
            headers {
                append(HttpHeaders.Authorization, "Bearer $accessToken")
            }
        }.body()

        return OAuthUserInfo(
            id = userInfo.id,
            email = userInfo.email,
            name = userInfo.name,
            provider = "google"
        )
    }

    private suspend fun getGitHubUserInfo(accessToken: String): OAuthUserInfo {
        val userInfo: GitHubUserInfo = client.get("https://api.github.com/user") {
            headers {
                append(HttpHeaders.Authorization, "Bearer $accessToken")
            }
        }.body()

        val email = userInfo.email ?: getGitHubPrimaryEmail(accessToken)

        return OAuthUserInfo(
            id = userInfo.id.toString(),
            email = email ?: throw Exception("No email found for GitHub user"),
            name = userInfo.name ?: userInfo.login,
            provider = "github"
        )
    }

    private suspend fun getGitHubPrimaryEmail(accessToken: String): String? {
        return try {
            val emails: List<GitHubEmail> = client.get("https://api.github.com/user/emails") {
                headers {
                    append(HttpHeaders.Authorization, "Bearer $accessToken")
                }
            }.body()
            emails.find { it.primary }?.email
        } catch (e: Exception) {
            null
        }
    }

    private fun getTokenUrl(provider: String): String {
        return when (provider) {
            "google" -> "https://oauth2.googleapis.com/token"
            "github" -> "https://github.com/login/oauth/access_token"
            else -> throw IllegalArgumentException("Unknown provider: $provider")
        }
    }
}