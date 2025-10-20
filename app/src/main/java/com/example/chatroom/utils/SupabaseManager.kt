package com.example.chatroom.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.chatroom.data.Message
import com.example.chatroom.data.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.UUID

class SupabaseManager(private val context: Context) {
    private val client = OkHttpClient()
    private val baseUrl = "https://lqnhdnvymuryeknooige.supabase.co/rest/v1"
    private val storageUrl = "https://lqnhdnvymuryeknooige.supabase.co/storage/v1"
    private val apiKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImxxbmhkbnZ5bXVyeWVrbm9vaWdlIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NTk5MDE3MTIsImV4cCI6MjA3NTQ3NzcxMn0.ft_CKg5pJVSi2MPoOJHXCSZh7ROFTNCZH322XlIqEfo"


    suspend fun uploadImage(imageUri: Uri): String? {
        return withContext(Dispatchers.IO) {
            try {

                val compressedBytes = compressImage(imageUri)
                if (compressedBytes == null) {
                    Log.e("SupabaseManager", "图片压缩失败")
                    return@withContext null
                }


                val fileName = "image_${System.currentTimeMillis()}.jpg"


                val requestBody = compressedBytes.toRequestBody("image/jpeg".toMediaType())

                val request = Request.Builder()
                    .url("$storageUrl/object/chat-images/$fileName")
                    .post(requestBody)
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "image/jpeg")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {

                        val imageUrl = "$storageUrl/object/public/chat-images/$fileName"
                        Log.d("SupabaseManager", "图片上传成功: $imageUrl")
                        imageUrl
                    } else {
                        val errorBody = response.body?.string()
                        Log.e("SupabaseManager", "图片上传失败: ${response.code} - $errorBody")
                        null
                    }
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "图片上传错误: ${e.message}")
                null
            }
        }
    }


    private suspend fun compressImage(imageUri: Uri): ByteArray? {
        return withContext(Dispatchers.IO) {
            try {

                val inputStream: InputStream? = context.contentResolver.openInputStream(imageUri)
                if (inputStream == null) {
                    Log.e("SupabaseManager", "无法打开图片输入流")
                    return@withContext null
                }


                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeStream(inputStream, null, options)
                inputStream.close()


                val newInputStream = context.contentResolver.openInputStream(imageUri)
                val bitmap = BitmapFactory.decodeStream(newInputStream)
                newInputStream?.close()

                if (bitmap == null) {
                    Log.e("SupabaseManager", "无法解码图片")
                    return@withContext null
                }


                val maxWidth = 800
                val maxHeight = 800
                var scaledBitmap = bitmap

                if (bitmap.width > maxWidth || bitmap.height > maxHeight) {
                    val scale = Math.min(
                        maxWidth.toFloat() / bitmap.width,
                        maxHeight.toFloat() / bitmap.height
                    )
                    val scaledWidth = (bitmap.width * scale).toInt()
                    val scaledHeight = (bitmap.height * scale).toInt()

                    scaledBitmap = Bitmap.createScaledBitmap(bitmap, scaledWidth, scaledHeight, true)
                    bitmap.recycle()
                }


                val outputStream = ByteArrayOutputStream()
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                scaledBitmap.recycle() // 回收缩放后的 bitmap

                outputStream.toByteArray()
            } catch (e: Exception) {
                Log.e("SupabaseManager", "图片压缩错误: ${e.message}")
                null
            }
        }
    }


    suspend fun registerUser(username: String, email: String, password: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val user = JSONObject().apply {
                    put("id", UUID.randomUUID().toString())
                    put("username", username)
                    put("email", email)
                    put("password", password)
                    put("created_at", System.currentTimeMillis().toString())
                }

                val jsonMediaType = "application/json; charset=utf-8".toMediaType()
                val requestBody = user.toString().toRequestBody(jsonMediaType)

                val request = Request.Builder()
                    .url("$baseUrl/users")
                    .post(requestBody)
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=minimal")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errorBody = response.body?.string()
                        Log.e("SupabaseManager", "注册失败: ${response.code} - $errorBody")
                    }
                    response.isSuccessful
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "注册错误: ${e.message}")
                false
            }
        }
    }


    suspend fun loginUser(email: String, password: String): User? {
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("$baseUrl/users?email=eq.$email&password=eq.$password&select=*")
                    .get()
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = response.body?.string() ?: "[]"
                        val jsonArray = JSONArray(json)
                        if (jsonArray.length() > 0) {
                            val userObj = jsonArray.getJSONObject(0)
                            User(
                                id = userObj.getString("id"),
                                username = userObj.getString("username"),
                                email = userObj.getString("email")
                            )
                        } else null
                    } else null
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "登录错误: ${e.message}")
                null
            }
        }
    }


    suspend fun sendMessage(senderId: String, senderName: String, content: String, chatType: String = "group", receiverId: String = ""): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val message = JSONObject().apply {
                    put("id", UUID.randomUUID().toString())
                    put("sender_id", senderId)
                    put("sender_name", senderName)
                    put("content", content)
                    put("message_type", "text")
                    put("chat_type", chatType)
                    put("receiver_id", receiverId)
                    put("timestamp", System.currentTimeMillis().toString())
                }

                val jsonMediaType = "application/json; charset=utf-8".toMediaType()
                val requestBody = message.toString().toRequestBody(jsonMediaType)

                val request = Request.Builder()
                    .url("$baseUrl/messages")
                    .post(requestBody)
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=minimal")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e("SupabaseManager", "发送消息失败: ${response.code}")
                    }
                    response.isSuccessful
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "发送消息错误: ${e.message}")
                false
            }
        }
    }


    suspend fun sendImageMessage(senderId: String, senderName: String, imageUrl: String, chatType: String = "group", receiverId: String = ""): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val message = JSONObject().apply {
                    put("id", UUID.randomUUID().toString())
                    put("sender_id", senderId)
                    put("sender_name", senderName)
                    put("content", "[图片]")
                    put("message_type", "image")
                    put("chat_type", chatType)
                    put("receiver_id", receiverId)
                    put("timestamp", System.currentTimeMillis().toString())
                    put("image_url", imageUrl)
                }

                val jsonMediaType = "application/json; charset=utf-8".toMediaType()
                val requestBody = message.toString().toRequestBody(jsonMediaType)

                val request = Request.Builder()
                    .url("$baseUrl/messages")
                    .post(requestBody)
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=minimal")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errorBody = response.body?.string()
                        Log.e("SupabaseManager", "发送图片消息失败: ${response.code} - $errorBody")
                    } else {
                        Log.d("SupabaseManager", "图片消息发送成功")
                    }
                    response.isSuccessful
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "发送图片消息错误: ${e.message}")
                false
            }
        }
    }


    suspend fun sendPrivateMessage(senderId: String, senderName: String, content: String, receiverId: String): Boolean {
        return sendMessage(senderId, senderName, content, "private", receiverId)
    }


    suspend fun getGroupMessages(): List<Message> {
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("$baseUrl/messages?chat_type=eq.group&select=*&order=timestamp.asc")
                    .get()
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = response.body?.string() ?: "[]"
                        val jsonArray = JSONArray(json)
                        val messages = mutableListOf<Message>()
                        for (i in 0 until jsonArray.length()) {
                            val msgObj = jsonArray.getJSONObject(i)
                            messages.add(
                                Message(
                                    id = msgObj.getString("id"),
                                    senderId = msgObj.getString("sender_id"),
                                    senderName = msgObj.getString("sender_name"),
                                    content = msgObj.getString("content"),
                                    messageType = msgObj.getString("message_type"),
                                    chatType = msgObj.getString("chat_type"),
                                    receiverId = msgObj.optString("receiver_id", ""),
                                    timestamp = msgObj.getString("timestamp"),
                                    imageUrl = msgObj.optString("image_url", "")
                                )
                            )
                        }
                        messages
                    } else emptyList()
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "获取群聊消息错误: ${e.message}")
                emptyList()
            }
        }
    }


    suspend fun getPrivateMessages(currentUserId: String, otherUserId: String): List<Message> {
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("$baseUrl/messages?chat_type=eq.private&" +
                            "or=(and(sender_id.eq.$currentUserId,receiver_id.eq.$otherUserId),and(sender_id.eq.$otherUserId,receiver_id.eq.$currentUserId))&" +
                            "select=*&order=timestamp.asc")
                    .get()
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = response.body?.string() ?: "[]"
                        Log.d("SupabaseManager", "私聊消息响应: $json")
                        val jsonArray = JSONArray(json)
                        val messages = mutableListOf<Message>()
                        for (i in 0 until jsonArray.length()) {
                            val msgObj = jsonArray.getJSONObject(i)
                            messages.add(
                                Message(
                                    id = msgObj.getString("id"),
                                    senderId = msgObj.getString("sender_id"),
                                    senderName = msgObj.getString("sender_name"),
                                    content = msgObj.getString("content"),
                                    messageType = msgObj.getString("message_type"),
                                    chatType = msgObj.getString("chat_type"),
                                    receiverId = msgObj.optString("receiver_id", ""),
                                    timestamp = msgObj.getString("timestamp"),
                                    imageUrl = msgObj.optString("image_url", "")
                                )
                            )
                        }
                        Log.d("SupabaseManager", "加载了 ${messages.size} 条私聊消息")
                        messages
                    } else {
                        Log.e("SupabaseManager", "获取私聊消息失败: ${response.code}")
                        emptyList()
                    }
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "获取私聊消息错误: ${e.message}")
                emptyList()
            }
        }
    }


    suspend fun getAllUsers(): List<User> {
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("$baseUrl/users?select=id,username,email")
                    .get()
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = response.body?.string() ?: "[]"
                        val jsonArray = JSONArray(json)
                        val users = mutableListOf<User>()
                        for (i in 0 until jsonArray.length()) {
                            val userObj = jsonArray.getJSONObject(i)
                            users.add(
                                User(
                                    id = userObj.getString("id"),
                                    username = userObj.getString("username"),
                                    email = userObj.getString("email")
                                )
                            )
                        }
                        users
                    } else emptyList()
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "获取用户列表错误: ${e.message}")
                emptyList()
            }
        }
    }


    suspend fun isEmailExists(email: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("$baseUrl/users?email=eq.$email&select=id")
                    .get()
                    .addHeader("apikey", apiKey)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = response.body?.string() ?: "[]"
                        val jsonArray = JSONArray(json)
                        jsonArray.length() > 0
                    } else false
                }
            } catch (e: Exception) {
                Log.e("SupabaseManager", "检查邮箱错误: ${e.message}")
                false
            }
        }
    }
}