package com.example.data.model

data class SparePart(
    val id: String,
    val description: String,
    val code: String = "",
    val quantity: Int = 1,
    val unitPrice: Double = 0.0
)
