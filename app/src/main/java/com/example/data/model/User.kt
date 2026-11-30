package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val email: String,
    val passwordHash: String,
    val fullName: String,
    val dni: String,
    val role: String, // "MECANICO", "SUPERVISOR", "ADMIN"
    val seriesPrefix: String = "020",
    val staName: String = "SERVICIO TÉCNICO AUTORIZADO (STA)"
)

@Entity(
    tableName = "user_sequence_counters"
)
data class UserSequenceCounter(
    @PrimaryKey
    val userId: Long,
    val seriesPrefix: String,
    val lastAssignedNumber: Int
)
