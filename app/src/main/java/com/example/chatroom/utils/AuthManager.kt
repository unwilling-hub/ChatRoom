package com.example.chatroom.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.chatroom.data.User

class AuthManager(private val context: Context) {
    private val sharedPref: SharedPreferences = context.getSharedPreferences("chatroom_prefs", Context.MODE_PRIVATE)

    fun saveCurrentUser(user: User) {
        sharedPref.edit().apply {
            putString("user_id", user.id)
            putString("username", user.username)
            putString("email", user.email)
        }.apply()
    }

    fun getCurrentUser(): User? {
        val id = sharedPref.getString("user_id", null)
        val username = sharedPref.getString("username", null)
        val email = sharedPref.getString("email", null)

        return if (id != null && username != null && email != null) {
            User(id = id, username = username, email = email)
        } else {
            null
        }
    }

    fun logout() {
        sharedPref.edit().clear().apply()
    }

    fun isLoggedIn(): Boolean {
        return getCurrentUser() != null
    }
}