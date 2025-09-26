package com.iut.sae.repositories

import com.iut.sae.domain.entities.User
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
    suspend fun findById(id: Long): Result<User?>
    suspend fun findByEmail(email: String): Result<User?>
    suspend fun create(user: User): Result<User>
    suspend fun update(id: Long, user: User): Result<User>
    suspend fun delete(id: Long): Result<Boolean>
}

class UserRepositoryImpl(private val dataSource: DataSource) : UserRepository {

    init {
        createTableIfNotExists()
    }

    private fun createTableIfNotExists() {
        dataSource.connection.use { connection ->
            val sql = """
                CREATE TABLE IF NOT EXISTS users (
                    id BIGINT PRIMARY KEY AUTO_INCREMENT,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(255) NOT NULL UNIQUE,
                    age INT NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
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

    override suspend fun findById(id: Long): Result<User?> {
        return try {
            dataSource.connection.use { connection ->
                val sql = "SELECT * FROM users WHERE id = ?"
                val statement = connection.prepareStatement(sql)
                statement.setLong(1, id)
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
                    INSERT INTO users (name, email, age, created_at, updated_at) 
                    VALUES (?, ?, ?, ?, ?)
                """.trimIndent()
                
                val statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
                statement.setString(1, user.name)
                statement.setString(2, user.email)
                statement.setInt(3, user.age)
                statement.setTimestamp(4, java.sql.Timestamp.valueOf(user.createdAt))
                statement.setTimestamp(5, java.sql.Timestamp.valueOf(user.updatedAt))
                
                val affectedRows = statement.executeUpdate()
                if (affectedRows == 0) {
                    return Result.Failure(DomainError.Internal("Creating user failed, no rows affected"))
                }
                
                val generatedKeys = statement.generatedKeys
                if (generatedKeys.next()) {
                    val id = generatedKeys.getLong(1)
                    Result.Success(user.copy(id = id))
                } else {
                    Result.Failure(DomainError.Internal("Creating user failed, no ID obtained"))
                }
            }
        } catch (e: Exception) {
            if (e.message?.contains("Duplicate entry") == true && e.message?.contains("email") == true) {
                Result.Failure(DomainError.AlreadyExists("User", "email", user.email))
            } else {
                Result.Failure(DomainError.Internal("Failed to create user", e))
            }
        }
    }

    override suspend fun update(id: Long, user: User): Result<User> {
        return try {
            dataSource.connection.use { connection ->
                val sql = """
                    UPDATE users 
                    SET name = ?, email = ?, age = ?, updated_at = ? 
                    WHERE id = ?
                """.trimIndent()
                
                val statement = connection.prepareStatement(sql)
                statement.setString(1, user.name)
                statement.setString(2, user.email)
                statement.setInt(3, user.age)
                statement.setTimestamp(4, java.sql.Timestamp.valueOf(LocalDateTime.now()))
                statement.setLong(5, id)
                
                val affectedRows = statement.executeUpdate()
                if (affectedRows == 0) {
                    Result.Failure(DomainError.NotFound("User", id))
                } else {
                    Result.Success(user.copy(id = id, updatedAt = LocalDateTime.now()))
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

    override suspend fun delete(id: Long): Result<Boolean> {
        return try {
            dataSource.connection.use { connection ->
                val sql = "DELETE FROM users WHERE id = ?"
                val statement = connection.prepareStatement(sql)
                statement.setLong(1, id)
                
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

    private fun ResultSet.toUser(): User {
        return User(
            id = getLong("id"),
            name = getString("name"),
            email = getString("email"),
            age = getInt("age"),
            createdAt = getTimestamp("created_at").toLocalDateTime(),
            updatedAt = getTimestamp("updated_at").toLocalDateTime()
        )
    }
}