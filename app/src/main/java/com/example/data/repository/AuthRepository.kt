package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AuthRepository(private val database: AppDatabase) {

    private val userDao = database.userDao()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    suspend fun login(email: String, password: String): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        val user = userDao.getUserByEmail(trimmedEmail)
        return if (user != null && user.passwordHash == password.trim()) {
            _currentUser.value = user
            Result.success(user)
        } else {
            Result.failure(Exception("Correo o contraseña incorrectos. Verifique sus credenciales."))
        }
    }

    suspend fun register(
        email: String,
        password: String,
        fullName: String,
        dni: String,
        role: String,
        seriesPrefix: String = "020",
        staName: String = "SERVICIO TÉCNICO AUTORIZADO (STA)"
    ): Result<User> {
        val trimmedEmail = email.trim().lowercase()
        val existing = userDao.getUserByEmail(trimmedEmail)
        if (existing != null) {
            return Result.failure(Exception("El correo ya se encuentra registrado."))
        }
        val newUser = User(
            email = trimmedEmail,
            passwordHash = password.trim(),
            fullName = fullName.trim(),
            dni = dni.trim(),
            role = role,
            seriesPrefix = seriesPrefix.ifBlank { "020" },
            staName = staName.ifBlank { "SERVICIO TÉCNICO AUTORIZADO (STA)" }
        )
        val id = userDao.insertUser(newUser)
        val registeredUser = newUser.copy(id = id)
        _currentUser.value = registeredUser
        return Result.success(registeredUser)
    }

    fun logout() {
        _currentUser.value = null
    }

    fun setCurrentUserDirectly(user: User) {
        _currentUser.value = user
    }
}
