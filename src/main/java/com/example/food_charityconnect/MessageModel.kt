package com.example.food_charityconnect

data class MessageModel(
    var message: String? = null,
    var senderId: String? = null,
    var senderName: String? = null,
    var timestamp: Long? = 0L,
    var isRead: Boolean? = false
)