import com.iut.sae.domain.dto.CreateUserDto
import com.iut.sae.domain.errors.Result
import com.iut.sae.domain.validators.CreateUserValidator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.iut.sae.domain.errors.DomainError
import com.iut.sae.domain.errors.FieldError

class CreateUserValidatorTest {

    private val validator = CreateUserValidator()

    @Test
    fun `should return success when all fields are valid`() {
        val validDto = CreateUserDto (
            name = "Arhtur Jochum",
            email = "arthur.jochum@gmail.com",
            age = 21,
        )

        val result = validator.validate(validDto)

        assertTrue(result is Result.Success)
        assertEquals(validDto,result.data)
    }

    @Test 
    fun `should return failure when name is empty`() {
        val invalidDto = CreateUserDto (
            name = "",
            email = "arthur.jochum@gmail.com",
            age = 21,
        )

        val result = validator.validate(invalidDto)
        
        assertTrue(result is Result.Failure)
        val error = result.error as DomainError.ValidationFailed
        
        assertEquals(1, error.errors.size)
        
        assertEquals("name", error.errors[0].field)
        assertEquals("Name is required", error.errors[0].message)
    }
    
    @Test
    fun `should return multiple errors when multiple fields are invalid`() {
        val invalidDto = CreateUserDto (
            name = "A",  
            email = "invalidemail",  
            age = 17,
        )

        val result = validator.validate(invalidDto)
        
        assertTrue(result is Result.Failure)
        val error = result.error as DomainError.ValidationFailed


        assertEquals(3, error.errors.size)
        

        assertTrue(error.errors.any { it.field == "name" && it.message.contains("at least 2 characters") })
        assertTrue(error.errors.any { it.field == "email" && it.message.contains("Invalid email") })
        assertTrue(error.errors.any { it.field == "age" && it.message.contains("at least 18") })
    }
 }