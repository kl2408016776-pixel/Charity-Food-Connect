package com.example.food_charityconnect

data class PostModel(
    var postId: String = "",
    var donatorId: String = "",
    var receiverId: String = "", // New field to track who claimed it
    var foodName: String = "",
    var expiryDate: String = "",
    var location: String = "",
    var description: String = "",
    var imageUrl: String = "",
    var status: String = "Available",
    var timestamp: Long = 0L
)
