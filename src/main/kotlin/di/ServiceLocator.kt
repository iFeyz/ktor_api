package com.iut.sae.di

import com.iut.sae.services.*
import com.iut.sae.repositories.*
import org.postgresql.ds.PGSimpleDataSource
import org.h2.jdbcx.JdbcDataSource
import javax.sql.DataSource

class ServiceLocator(private val useInMemoryDb: Boolean = false) {
    
    // Database -> Need better class support ( Singleton -> Object )
    val dataSource: DataSource by lazy {
        if (useInMemoryDb) {
            // H2 in-memory database for testing/development
            JdbcDataSource().apply {
                setURL("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE;MODE=PostgreSQL")
                user = "sa"
                password = ""
            }
        } else {
            // PostgreSQL for production
            PGSimpleDataSource().apply {
                setURL("jdbc:postgresql://localhost:5432/iut")
            }
        }
    }
    
    // Repositories
    val userRepository by lazy {
        UserRepositoryImpl(dataSource)
    }
    
    // Services
    val healthService by lazy {
        HealthService()
    }
    
    val userService by lazy {
        UserService(userRepository)
    }
    
    // Authentication services
    val authService by lazy {
        com.iut.sae.app.auth.AuthService()
    }
    
    val authUserService by lazy {
        com.iut.sae.services.AuthUserService(userRepository, authService)
    }
}