package com.example.chatroom.data

data class Message(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val content: String = "",
    val messageType: String = "text",
    val chatType: String = "group",
    val receiverId: String = "",
    val timestamp: String = "",
    val imageUrl: String = ""
)