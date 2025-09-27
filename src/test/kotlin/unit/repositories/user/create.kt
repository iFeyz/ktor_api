package com.iut.sae.unit.repositories.user

import com.iut.sae.domain.entities.User
import com.iut.sae.domain.errors.DomainError
import com.iut.sae.domain.errors.Result
import com.iut.sae.repositories.UserRepositoryImpl
import io.mockk.*
import kotlinx.coroutines.runBlocking
import java.sql.*
import java.time.LocalDateTime
import javax.sql.DataSource
import kotlin.test.*

class UserRepositoryCreateTest {

@Test
fun `create should return user with generated ID when successful`() = runBlocking {

    val mockDataSource = mockk<DataSource>()
    val mockConnection = mockk<Connection>(relaxed = true)
    val mockStatement = mockk<PreparedStatement>(relaxed = true)
    val mockGeneratedKeys = mockk<ResultSet>(relaxed = true)
    val mockCreateStatement = mockk<Statement>(relaxed = true)
    
    val userToCreate = User(
        name = "New User",
        email = "new@example.com",
        age = 30
    )
    val now = LocalDateTime.now()
    
    every { mockDataSource.connection } returns mockConnection
    every { mockConnection.createStatement() } returns mockCreateStatement
    every { mockCreateStatement.execute(any()) } returns true
    every { mockConnection.close() } just Runs
    
    val repository = UserRepositoryImpl(mockDataSource)
    
    every { mockConnection.prepareStatement(any(), Statement.RETURN_GENERATED_KEYS) } returns mockStatement
    every { mockStatement.executeUpdate() } returns 1
    every { mockStatement.generatedKeys } returns mockGeneratedKeys
    every { mockGeneratedKeys.next() } returns true
    every { mockGeneratedKeys.getLong(1) } returns 42L 
    
    
    val result = repository.create(userToCreate)
    
    assertTrue(result is Result.Success)
    val createdUser = (result as Result.Success).data
    assertEquals(42L, createdUser.id)
    assertEquals("New User", createdUser.name)
    assertEquals("new@example.com", createdUser.email)
    assertEquals(30, createdUser.age)
    
    verify { mockStatement.setString(1, "New User") }
    verify { mockStatement.setString(2, "new@example.com") }
    verify { mockStatement.setInt(3, 30) }
    verify { mockStatement.executeUpdate() }
    verify { mockGeneratedKeys.getLong(1) }
}

@Test
fun `create should return failure when no rows affected`() = runBlocking {


    val mockDataSource = mockk<DataSource>()
    val mockConnection = mockk<Connection>(relaxed = true)
    val mockStatement = mockk<PreparedStatement>(relaxed = true)
    val mockCreateStatement = mockk<Statement>(relaxed = true)
    
    val userToCreate = User(name = "Test", email = "test@test.com", age = 25)
    
    every { mockDataSource.connection } returns mockConnection
    every { mockConnection.createStatement() } returns mockCreateStatement
    every { mockCreateStatement.execute(any()) } returns true
    every { mockConnection.close() } just Runs
    
    val repository = UserRepositoryImpl(mockDataSource)
    
    every { mockConnection.prepareStatement(any(), Statement.RETURN_GENERATED_KEYS) } returns mockStatement
    every { mockStatement.executeUpdate() } returns 0 
    
    val result = repository.create(userToCreate)
    
    assertTrue(result is Result.Failure)
    val error = (result as Result.Failure).error
    assertTrue(error is DomainError.Internal)
    assertEquals("Creating user failed, no rows affected", error.message)
    
    verify { mockStatement.executeUpdate() }
    verify(exactly = 0) { mockStatement.generatedKeys }
}

@Test
fun `create should return failure when no ID generated`() = runBlocking {

    val mockDataSource = mockk<DataSource>()
    val mockConnection = mockk<Connection>(relaxed = true)
    val mockStatement = mockk<PreparedStatement>(relaxed = true)
    val mockGeneratedKeys = mockk<ResultSet>(relaxed = true)
    val mockCreateStatement = mockk<Statement>(relaxed = true)
    
    val userToCreate = User(name = "Test", email = "test@test.com", age = 25)
    
    every { mockDataSource.connection } returns mockConnection
    every { mockConnection.createStatement() } returns mockCreateStatement
    every { mockCreateStatement.execute(any()) } returns true
    every { mockConnection.close() } just Runs
    
    val repository = UserRepositoryImpl(mockDataSource)
    
    every { mockConnection.prepareStatement(any(), Statement.RETURN_GENERATED_KEYS) } returns mockStatement
    every { mockStatement.executeUpdate() } returns 1
    every { mockStatement.generatedKeys } returns mockGeneratedKeys
    every { mockGeneratedKeys.next() } returns false 
    
    val result = repository.create(userToCreate)
    
    assertTrue(result is Result.Failure)
    val error = (result as Result.Failure).error
    assertTrue(error is DomainError.Internal)
    assertEquals("Creating user failed, no ID obtained", error.message)
    
    verify { mockStatement.executeUpdate() }
    verify { mockGeneratedKeys.next() }
}

@Test
fun `create should return AlreadyExists when email duplicate`() = runBlocking {

    val mockDataSource = mockk<DataSource>()
    val mockConnection = mockk<Connection>(relaxed = true)
    val mockStatement = mockk<PreparedStatement>(relaxed = true)
    val mockCreateStatement = mockk<Statement>(relaxed = true)
    
    val userToCreate = User(name = "Test", email = "existing@test.com", age = 25)
    
    every { mockDataSource.connection } returns mockConnection
    every { mockConnection.createStatement() } returns mockCreateStatement
    every { mockCreateStatement.execute(any()) } returns true
    every { mockConnection.close() } just Runs
    
    val repository = UserRepositoryImpl(mockDataSource)
    
    every { mockConnection.prepareStatement(any(), Statement.RETURN_GENERATED_KEYS) } returns mockStatement
    every { mockStatement.executeUpdate() } throws SQLException("Duplicate entry 'existing@test.com' for key 'email'")
    
    val result = repository.create(userToCreate)
    
    
    assertTrue(result is Result.Failure)
    val error = (result as Result.Failure).error
    assertTrue(error is DomainError.AlreadyExists)
    assertEquals("User", (error as DomainError.AlreadyExists).resource)
    assertEquals("email", error.field)
    assertEquals("existing@test.com", error.value)
    
    verify { mockStatement.executeUpdate() }
}

@Test
fun `create should return Internal error when general SQL exception`() = runBlocking {
    val mockDataSource = mockk<DataSource>()
    val mockConnection = mockk<Connection>(relaxed = true)
    val mockStatement = mockk<PreparedStatement>(relaxed = true)
    val mockCreateStatement = mockk<Statement>(relaxed = true)
    
    val userToCreate = User(name = "Test", email = "test@test.com", age = 25)
    
    // Mock construction
    every { mockDataSource.connection } returns mockConnection
    every { mockConnection.createStatement() } returns mockCreateStatement
    every { mockCreateStatement.execute(any()) } returns true
    every { mockConnection.close() } just Runs
    
    val repository = UserRepositoryImpl(mockDataSource)
    
    // Mock general SQL exception
    val sqlException = SQLException("Connection timeout")
    every { mockConnection.prepareStatement(any(), Statement.RETURN_GENERATED_KEYS) } returns mockStatement
    every { mockStatement.executeUpdate() } throws sqlException
    
    // 
    val result = repository.create(userToCreate)
    
    assertTrue(result is Result.Failure)
    val error = (result as Result.Failure).error
    assertTrue(error is DomainError.Internal)
    assertEquals("Failed to create user", error.message)
    assertEquals(sqlException, error.cause)
    
    verify { mockStatement.executeUpdate() }
}

@Test
fun `create should handle null exception message`() = runBlocking {

    val mockDataSource = mockk<DataSource>()
    val mockConnection = mockk<Connection>(relaxed = true)
    val mockStatement = mockk<PreparedStatement>(relaxed = true)
    val mockCreateStatement = mockk<Statement>(relaxed = true)
    
    val userToCreate = User(name = "Test", email = "test@test.com", age = 25)
    
    every { mockDataSource.connection } returns mockConnection
    every { mockConnection.createStatement() } returns mockCreateStatement
    every { mockCreateStatement.execute(any()) } returns true
    every { mockConnection.close() } just Runs
    
    val repository = UserRepositoryImpl(mockDataSource)
    
    every { mockConnection.prepareStatement(any(), Statement.RETURN_GENERATED_KEYS) } returns mockStatement
    every { mockStatement.executeUpdate() } throws SQLException(null as String?)
    
    val result = repository.create(userToCreate)
    
    assertTrue(result is Result.Failure)
    val error = (result as Result.Failure).error
    assertTrue(error is DomainError.Internal)
    assertEquals("Failed to create user", error.message)
}

@Test
fun `create should handle duplicate entry without email keyword`() = runBlocking {

    val mockDataSource = mockk<DataSource>()
    val mockConnection = mockk<Connection>(relaxed = true)
    val mockStatement = mockk<PreparedStatement>(relaxed = true)
    val mockCreateStatement = mockk<Statement>(relaxed = true)
    
    val userToCreate = User(name = "Test", email = "test@test.com", age = 25)
    
    every { mockDataSource.connection } returns mockConnection
    every { mockConnection.createStatement() } returns mockCreateStatement
    every { mockCreateStatement.execute(any()) } returns true
    every { mockConnection.close() } just Runs
    
    val repository = UserRepositoryImpl(mockDataSource)
    
    every { mockConnection.prepareStatement(any(), Statement.RETURN_GENERATED_KEYS) } returns mockStatement
    every { mockStatement.executeUpdate() } throws SQLException("Duplicate entry for key 'unique_name'")
    
    val result = repository.create(userToCreate)
    
    assertTrue(result is Result.Failure)
    val error = (result as Result.Failure).error
    assertTrue(error is DomainError.Internal) 
    assertEquals("Failed to create user", error.message)
}

@Test
fun `create should handle non-duplicate constraint violation`() = runBlocking {
    val mockDataSource = mockk<DataSource>()
    val mockConnection = mockk<Connection>(relaxed = true)
    val mockStatement = mockk<PreparedStatement>(relaxed = true)
    val mockCreateStatement = mockk<Statement>(relaxed = true)
    
    val userToCreate = User(name = "Test", email = "test@test.com", age = 25)
    
    every { mockDataSource.connection } returns mockConnection
    every { mockConnection.createStatement() } returns mockCreateStatement
    every { mockCreateStatement.execute(any()) } returns true
    every { mockConnection.close() } just Runs
    
    val repository = UserRepositoryImpl(mockDataSource)
    
    every { mockConnection.prepareStatement(any(), Statement.RETURN_GENERATED_KEYS) } returns mockStatement
    every { mockStatement.executeUpdate() } throws SQLException("CHECK constraint failed: age_positive")
    
    val result = repository.create(userToCreate)
    
    assertTrue(result is Result.Failure)
    val error = (result as Result.Failure).error
    assertTrue(error is DomainError.Internal)
    assertEquals("Failed to create user", error.message)
    }
}