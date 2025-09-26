package com.iut.sae.di

import com.iut.sae.services.*
import com.iut.sae.repositories.*
import org.h2.jdbcx.JdbcDataSource
import javax.sql.DataSource

class ServiceLocator {
    
    // Database
    val dataSource: DataSource by lazy {
        JdbcDataSource().apply {
            setURL("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
            user = "sa"
            password = ""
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
}