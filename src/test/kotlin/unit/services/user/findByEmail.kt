package com.iut.sae.unit.services.user

import com.iut.sae.domain.dto.CreateUserDto
import com.iut.sae.domain.entities.User
import com.iut.sae.domain.errors.DomainError
import com.iut.sae.domain.errors.Result
import com.iut.sae.repositories.UserRepository
import com.iut.sae.services.UserService

import io.mockk.*
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import java.util.UUID

class UserServiceFindByEmailTest {

    /*
    Full instruction coverage for createUser method in UserService class.
    */
    
    private val mockRepository = mockk<UserRepository>()
    private val userService = UserService(mockRepository)

    @Test
    fun `should return user successfully when email is unique`() = runBlocking {
        val createUserDto = CreateUserDto(
            name = "Arthur",
            email = "arthur@gmail.com",
            age = 25,
        )

        val userUuid = UUID.randomUUID().toString()

        val createdUser = User(
            id = userUuid,
            name = createUserDto.name,
            email = createUserDto.email,
            age = createUserDto.age
        )

        coEvery { mockRepository.findByEmail(createUserDto.email) } returns
        Result.Success(null)
                coEvery { mockRepository.create(any()) } returns
        Result.Success(createdUser)

        val result = userService.createUser(createUserDto)

        assertTrue(result is Result.Success)
        val responseDto = result.data
        assertEquals(userUuid, responseDto.id)
        assertEquals(createUserDto.name, responseDto.name)
        assertEquals(createUserDto.email, responseDto.email)
        assertEquals(createUserDto.age, responseDto.age)

        coVerify { mockRepository.findByEmail(createUserDto.email)}
        coVerify { mockRepository.create(any())}
    }

    @Test
    fun `should return failure when email is not unique`() = runBlocking {
        val createUserDto = CreateUserDto(
            name = "Arthur First",
            email = "arthur@gmail.com",
            age = 25,
        )

        val userUuid = UUID.randomUUID().toString()

        val existingUser = User(
            id = userUuid,
            name = "Existing User",
            email = "arthur@gmail.com",
            age = 30
        )

        
        coEvery { mockRepository.findByEmail(createUserDto.email) } returns
        Result.Success(existingUser) 

        val result = userService.createUser(createUserDto)

        assertTrue(result is Result.Failure)
        val error = result.error as DomainError.AlreadyExists
        assertEquals("User", error.resource)
        assertEquals("email", error.field)
        assertEquals(createUserDto.email, error.value)
        
        coVerify { mockRepository.findByEmail(createUserDto.email) }
        coVerify(exactly = 0) { mockRepository.create(any()) }
    }

    @Test
    fun `should fail when findByEmail fails`() = runBlocking {
        val dto = CreateUserDto("Arthur", "arthur@gmail.com", 35)
        val dbError = DomainError.Internal("DB connection lost")

        coEvery { mockRepository.findByEmail("arthur@gmail.com") } returns
            Result.Failure(dbError) 

        val result = userService.createUser(dto)

        assertTrue(result is Result.Failure)
        assertEquals(dbError, result.error)
        coVerify(exactly = 0) { mockRepository.create(any()) }
    }

    @Test
    fun `should fail when create fails`() = runBlocking {
        val dto = CreateUserDto("Arthur ", "arthur@gmail.com", 28)
        val createError = DomainError.Internal("Insert failed")

        coEvery { mockRepository.findByEmail("arthur@gmail.com") } returns
            Result.Success(null) 
        coEvery { mockRepository.create(any()) } returns
            Result.Failure(createError) 

        val result = userService.createUser(dto)

        assertTrue(result is Result.Failure)
        assertEquals(createError, result.error)
    }


}
