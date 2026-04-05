package com.example.food_charityconnect

data class UserModel(
    val uid: String? = null,
    val name: String? = null,
    val email: String? = null,
    val role: String? = null // "Donator" or "Receiver"
)
