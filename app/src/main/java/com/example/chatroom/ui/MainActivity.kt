package com.example.chatroom.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.chatroom.R
import com.example.chatroom.utils.AuthManager

class MainActivity : AppCompatActivity() {

    private lateinit var authManager: AuthManager
    private lateinit var tvWelcome: TextView
    private lateinit var btnLogout: LinearLayout
    private lateinit var btnGroupChat: LinearLayout
    private lateinit var btnUsers: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        Log.d("MainActivity", "onCreate started")

        authManager = AuthManager(this)

        initViews()
        setupClickListeners()
        updateUI()
    }

    private fun initViews() {
        tvWelcome = findViewById(R.id.tvWelcome)
        btnLogout = findViewById(R.id.btnLogout)
        btnGroupChat = findViewById(R.id.btnGroupChat)
        btnUsers = findViewById(R.id.btnUsers)
    }

    private fun setupClickListeners() {
        btnLogout.setOnClickListener {
            authManager.logout()
            finish()
        }

        btnGroupChat.setOnClickListener {
            try {
                val intent = Intent(this, ChatActivity::class.java)
                startActivity(intent)
            } catch (e: Exception) {
                Log.e("MainActivity", "启动ChatActivity错误: ${e.message}")
                Toast.makeText(this, "打开群聊失败", Toast.LENGTH_SHORT).show()
            }
        }

        btnUsers.setOnClickListener {
            Log.d("MainActivity", "用户列表按钮被点击")
            try {
                val intent = Intent(this, UsersActivity::class.java)
                startActivity(intent)
                Log.d("MainActivity", "UsersActivity启动成功")
            } catch (e: Exception) {
                Log.e("MainActivity", "启动UsersActivity错误: ${e.message}", e)
                Toast.makeText(this, "打开用户列表失败: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun updateUI() {
        val currentUser = authManager.getCurrentUser()
        if (currentUser != null) {
            tvWelcome.text = "欢迎，${currentUser.username}"
        } else {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        Log.d("MainActivity", "onResume")
    }

    override fun onPause() {
        super.onPause()
        Log.d("MainActivity", "onPause")
    }
}