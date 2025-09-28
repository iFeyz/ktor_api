package com.iut.sae.repositories

import com.iut.sae.domain.entities.User
import com.iut.sae.domain.entities.AuthProvider
import com.iut.sae.domain.errors.DomainError
import com.iut.sae.domain.errors.Result
import java.sql.Connection
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Statement
import java.time.LocalDateTime
import javax.sql.DataSource

interface UserRepository {
    suspend fun findAll(): Result<List<User>>
    suspend fun findById(id: String): Result<User?>
    suspend fun findByEmail(email: String): Result<User?>
    suspend fun create(user: User): Result<User>
    suspend fun update(id: String, user: User): Result<User>
    suspend fun findByOAuthId(oauthId: String, provider: AuthProvider): User?
    suspend fun delete(id: String): Result<Boolean>
}

class UserRepositoryImpl(private val dataSource: DataSource) : UserRepository {

    init {
        createTableIfNotExists()
    }

    private fun createTableIfNotExists() {
        dataSource.connection.use { connection ->
            val sql = """
                CREATE TABLE IF NOT EXISTS users (
                    id VARCHAR(255) PRIMARY KEY,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(255) NOT NULL UNIQUE,
                    age INT,
                    role VARCHAR(50) DEFAULT 'USER',
                    auth_provider VARCHAR(50) DEFAULT 'EMAIL',
                    oauth_id VARCHAR(255),
                    password_hash VARCHAR(255),
                    is_email_verified BOOLEAN DEFAULT FALSE,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """.trimIndent()
            
            connection.createStatement().execute(sql)
        }
    }

    override suspend fun findAll(): Result<List<User>> {
        return try {
            dataSource.connection.use { connection ->
                val sql = "SELECT * FROM users ORDER BY created_at DESC"
                val statement = connection.prepareStatement(sql)
                val resultSet = statement.executeQuery()
                
                val users = mutableListOf<User>()
                while (resultSet.next()) {
                    users.add(resultSet.toUser())
                }
                
                Result.Success(users)
            }
        } catch (e: Exception) {
            Result.Failure(DomainError.Internal("Failed to fetch users", e))
        }
    }

    override suspend fun findById(id: String): Result<User?> {
        return try {
            dataSource.connection.use { connection ->
                val sql = "SELECT * FROM users WHERE id = ?"
                val statement = connection.prepareStatement(sql)
                statement.setString(1, id)
                val resultSet = statement.executeQuery()
                
                val user = if (resultSet.next()) {
                    resultSet.toUser()
                } else {
                    null
                }
                
                Result.Success(user)
            }
        } catch (e: Exception) {
            Result.Failure(DomainError.Internal("Failed to fetch user", e))
        }
    }

    override suspend fun findByEmail(email: String): Result<User?> {
        return try {
            dataSource.connection.use { connection ->
                val sql = "SELECT * FROM users WHERE email = ?"
                val statement = connection.prepareStatement(sql)
                statement.setString(1, email)
                val resultSet = statement.executeQuery()
                
                val user = if (resultSet.next()) {
                    resultSet.toUser()
                } else {
                    null
                }
                
                Result.Success(user)
            }
        } catch (e: Exception) {
            Result.Failure(DomainError.Internal("Failed to fetch user by email", e))
        }
    }

    override suspend fun create(user: User): Result<User> {
        return try {
            dataSource.connection.use { connection ->
                val sql = """
                    INSERT INTO users (id, name, email, age, role, auth_provider, oauth_id, password_hash, is_email_verified, created_at, updated_at) 
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent()
                
                val statement = connection.prepareStatement(sql)
                statement.setString(1, user.id)
                statement.setString(2, user.name)
                statement.setString(3, user.email)
                if (user.age != null) {
                    statement.setInt(4, user.age)
                } else {
                    statement.setNull(4, java.sql.Types.INTEGER)
                }
                statement.setString(5, user.role.name)
                statement.setString(6, user.authProvider.name)
                statement.setString(7, user.oauthId)
                statement.setString(8, user.passwordHash)
                statement.setBoolean(9, user.isEmailVerified)
                statement.setTimestamp(10, java.sql.Timestamp.valueOf(user.createdAt))
                statement.setTimestamp(11, java.sql.Timestamp.valueOf(user.updatedAt))
                
                val affectedRows = statement.executeUpdate()
                if (affectedRows == 0) {
                    return Result.Failure(DomainError.Internal("Creating user failed, no rows affected"))
                }
                
                Result.Success(user)
            }
        } catch (e: Exception) {
            if (e.message?.contains("Duplicate entry") == true && e.message?.contains("email") == true) {
                Result.Failure(DomainError.AlreadyExists("User", "email", user.email))
            } else {
                Result.Failure(DomainError.Internal("Failed to create user", e))
            }
        }
    }

    override suspend fun update(id: String, user: User): Result<User> {
        return try {
            dataSource.connection.use { connection ->
                val sql = """
                    UPDATE users 
                    SET name = ?, email = ?, age = ?, role = ?, auth_provider = ?, oauth_id = ?, password_hash = ?, is_email_verified = ?, updated_at = ? 
                    WHERE id = ?
                """.trimIndent()
                
                val statement = connection.prepareStatement(sql)
                statement.setString(1, user.name)
                statement.setString(2, user.email)
                if (user.age != null) {
                    statement.setInt(3, user.age)
                } else {
                    statement.setNull(3, java.sql.Types.INTEGER)
                }
                statement.setString(4, user.role.name)
                statement.setString(5, user.authProvider.name)
                statement.setString(6, user.oauthId)
                statement.setString(7, user.passwordHash)
                statement.setBoolean(8, user.isEmailVerified)
                statement.setTimestamp(9, java.sql.Timestamp.valueOf(LocalDateTime.now()))
                statement.setString(10, id)
                
                val affectedRows = statement.executeUpdate()
                if (affectedRows == 0) {
                    Result.Failure(DomainError.NotFound("User", id))
                } else {
                    Result.Success(user.copy(updatedAt = LocalDateTime.now()))
                }
            }
        } catch (e: Exception) {
            if (e.message?.contains("Duplicate entry") == true && e.message?.contains("email") == true) {
                Result.Failure(DomainError.AlreadyExists("User", "email", user.email))
            } else {
                Result.Failure(DomainError.Internal("Failed to update user", e))
            }
        }
    }

    override suspend fun delete(id: String): Result<Boolean> {
        return try {
            dataSource.connection.use { connection ->
                val sql = "DELETE FROM users WHERE id = ?"
                val statement = connection.prepareStatement(sql)
                statement.setString(1, id)
                
                val affectedRows = statement.executeUpdate()
                if (affectedRows == 0) {
                    Result.Failure(DomainError.NotFound("User", id))
                } else {
                    Result.Success(true)
                }
            }
        } catch (e: Exception) {
            Result.Failure(DomainError.Internal("Failed to delete user", e))
        }
    }

    override suspend fun findByOAuthId(oauthId: String, provider: AuthProvider): User? {
        return try {
            dataSource.connection.use { connection ->
                val sql = "SELECT * FROM users WHERE oauth_id = ? AND auth_provider = ?"
                val statement = connection.prepareStatement(sql)
                statement.setString(1, oauthId)
                statement.setString(2, provider.name)
                val resultSet = statement.executeQuery()
                
                if (resultSet.next()) {
                    resultSet.toUser()
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun ResultSet.toUser(): User {
        return User(
            id = getString("id"),
            name = getString("name"),
            email = getString("email"),
            age = getObject("age") as? Int,
            role = com.iut.sae.domain.entities.Role.valueOf(getString("role")),
            authProvider = AuthProvider.valueOf(getString("auth_provider")),
            oauthId = getString("oauth_id"),
            passwordHash = getString("password_hash"),
            isEmailVerified = getBoolean("is_email_verified"),
            createdAt = getTimestamp("created_at").toLocalDateTime(),
            updatedAt = getTimestamp("updated_at").toLocalDateTime()
        )
    }
}