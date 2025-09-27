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

class UserRepositoryFindByIdTest {

    @Test
    fun `findById should return user when found in database`() = runBlocking {
        val mockDataSource = mockk<DataSource>()
        val mockConnection = mockk<Connection>(relaxed = true)
        val mockStatement = mockk<PreparedStatement>(relaxed = true)
        val mockResultSet = mockk<ResultSet>(relaxed = true)
        val mockCreateStatement = mockk<Statement>(relaxed = true)
        
        val userId = 42L
        val now = LocalDateTime.now()
        
        every { mockDataSource.connection } returns mockConnection
        every { mockConnection.createStatement() } returns mockCreateStatement
        every { mockCreateStatement.execute(any()) } returns true
        every { mockConnection.close() } just Runs
        
        val repository = UserRepositoryImpl(mockDataSource)
        
        every { mockConnection.prepareStatement(any()) } returns mockStatement
        every { mockStatement.executeQuery() } returns mockResultSet
        
        every { mockResultSet.next() } returns true
        every { mockResultSet.getLong("id") } returns userId
        every { mockResultSet.getString("name") } returns "Test User"
        every { mockResultSet.getString("email") } returns "test@example.com"
        every { mockResultSet.getInt("age") } returns 25
        every { mockResultSet.getTimestamp("created_at") } returns Timestamp.valueOf(now)
        every { mockResultSet.getTimestamp("updated_at") } returns Timestamp.valueOf(now)
        
        val result = repository.findById(userId)
        
        
        assertTrue(result is Result.Success)
        val user = (result as Result.Success).data
        assertNotNull(user)
        assertEquals(42L, user!!.id)
        assertEquals("Test User", user.name)
        assertEquals("test@example.com", user.email)
        assertEquals(25, user.age)
        
        verify { mockStatement.setLong(1, userId) }
        verify { mockResultSet.next() }
        verify { mockResultSet.getString("name") }
    }

    @Test
    fun `findById should return null when user not found`() = runBlocking {
        
        val mockDataSource = mockk<DataSource>()
        val mockConnection = mockk<Connection>(relaxed = true)
        val mockStatement = mockk<PreparedStatement>(relaxed = true)
        val mockResultSet = mockk<ResultSet>(relaxed = true)
        val mockCreateStatement = mockk<Statement>(relaxed = true)
        
        
        every { mockDataSource.connection } returns mockConnection
        every { mockConnection.createStatement() } returns mockCreateStatement
        every { mockCreateStatement.execute(any()) } returns true
        every { mockConnection.close() } just Runs
        
        val repository = UserRepositoryImpl(mockDataSource)
        
        
        every { mockConnection.prepareStatement(any()) } returns mockStatement
        every { mockStatement.executeQuery() } returns mockResultSet
        every { mockResultSet.next() } returns false // No data
        
        
        val result = repository.findById(999L)
        
        
        assertTrue(result is Result.Success)
        val user = (result as Result.Success).data
        assertNull(user)
        
        verify { mockStatement.setLong(1, 999L) }
        verify { mockResultSet.next() }
    }

    @Test
    fun `findById should return failure when SQL exception occurs`() = runBlocking {
        
        val mockDataSource = mockk<DataSource>()
        val mockConnection = mockk<Connection>(relaxed = true)
        val mockStatement = mockk<PreparedStatement>(relaxed = true)
        val mockCreateStatement = mockk<Statement>(relaxed = true)
        
        
        every { mockDataSource.connection } returns mockConnection
        every { mockConnection.createStatement() } returns mockCreateStatement
        every { mockCreateStatement.execute(any()) } returns true
        every { mockConnection.close() } just Runs
        
        val repository = UserRepositoryImpl(mockDataSource)
        
        
        every { mockConnection.prepareStatement(any()) } returns mockStatement
        every { mockStatement.executeQuery() } throws SQLException("Connection lost")
        
        
        val result = repository.findById(1L)
        
        
        assertTrue(result is Result.Failure)
        val error = (result as Result.Failure).error
        assertTrue(error is DomainError.Internal)
        assertEquals("Failed to fetch user", error.message)
        assertTrue(error.cause is SQLException)
        
        verify { mockStatement.setLong(1, 1L) }
    }
}