package com.example.chatroom.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.chatroom.data.Message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ChatManager(private val context: Context) {
    val supabaseManager = SupabaseManager(context)
    private val authManager = AuthManager(context)
    private var messagePollingJob: Job? = null
    private var privateMessagePollingJob: Job? = null

    var onNewMessages: ((List<Message>) -> Unit)? = null
    var onNewPrivateMessages: ((List<Message>) -> Unit)? = null


    fun startMessagePolling() {
        stopMessagePolling()
        messagePollingJob = CoroutineScope(Dispatchers.IO).launch {
            while (true) {
                try {
                    val messages = supabaseManager.getGroupMessages()
                    onNewMessages?.invoke(messages)
                } catch (e: Exception) {
                    Log.e("ChatManager", "轮询群聊消息错误: ${e.message}")
                }
                delay(2000) // 每2秒轮询一次
            }
        }
    }


    fun startPrivateMessagePolling(currentUserId: String, otherUserId: String) {
        stopPrivateMessagePolling()
        privateMessagePollingJob = CoroutineScope(Dispatchers.IO).launch {
            while (true) {
                try {
                    val messages = supabaseManager.getPrivateMessages(currentUserId, otherUserId)
                    onNewPrivateMessages?.invoke(messages)
                } catch (e: Exception) {
                    Log.e("ChatManager", "轮询私聊消息错误: ${e.message}")
                }
                delay(2000) // 每2秒轮询一次
            }
        }
    }

    fun stopMessagePolling() {
        messagePollingJob?.cancel()
        messagePollingJob = null
    }

    fun stopPrivateMessagePolling() {
        privateMessagePollingJob?.cancel()
        privateMessagePollingJob = null
    }

    suspend fun sendGroupMessage(content: String): Boolean {
        val currentUser = authManager.getCurrentUser() ?: return false
        return supabaseManager.sendMessage(
            senderId = currentUser.id,
            senderName = currentUser.username,
            content = content,
            chatType = "group"
        )
    }

    suspend fun sendPrivateMessage(content: String, receiverId: String, receiverName: String): Boolean {
        val currentUser = authManager.getCurrentUser() ?: return false
        return supabaseManager.sendMessage(
            senderId = currentUser.id,
            senderName = currentUser.username,
            content = content,
            chatType = "private",
            receiverId = receiverId
        )
    }


    suspend fun uploadAndSendGroupImage(imageUri: Uri): Boolean {
        val currentUser = authManager.getCurrentUser() ?: return false
        val imageUrl = supabaseManager.uploadImage(imageUri)
        return if (imageUrl != null) {
            supabaseManager.sendImageMessage(
                senderId = currentUser.id,
                senderName = currentUser.username,
                imageUrl = imageUrl,
                chatType = "group"
            )
        } else {
            false
        }
    }


    suspend fun uploadAndSendPrivateImage(imageUri: Uri, receiverId: String, receiverName: String): Boolean {
        val currentUser = authManager.getCurrentUser() ?: return false
        val imageUrl = supabaseManager.uploadImage(imageUri)
        return if (imageUrl != null) {
            supabaseManager.sendImageMessage(
                senderId = currentUser.id,
                senderName = currentUser.username,
                imageUrl = imageUrl,
                chatType = "private",
                receiverId = receiverId
            )
        } else {
            false
        }
    }

    // 发送测试图片（使用网络URL）
    suspend fun sendGroupImage(imageUrl: String): Boolean {
        val currentUser = authManager.getCurrentUser() ?: return false
        return supabaseManager.sendImageMessage(
            senderId = currentUser.id,
            senderName = currentUser.username,
            imageUrl = imageUrl,
            chatType = "group"
        )
    }

    suspend fun sendPrivateImage(imageUrl: String, receiverId: String, receiverName: String): Boolean {
        val currentUser = authManager.getCurrentUser() ?: return false
        return supabaseManager.sendImageMessage(
            senderId = currentUser.id,
            senderName = currentUser.username,
            imageUrl = imageUrl,
            chatType = "private",
            receiverId = receiverId
        )
    }
}