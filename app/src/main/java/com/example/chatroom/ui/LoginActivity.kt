package com.example.chatroom.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.chatroom.R
import com.example.chatroom.utils.AuthManager
import com.example.chatroom.utils.SupabaseManager
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var authManager: AuthManager
    private lateinit var supabaseManager: SupabaseManager
    private val scope = MainScope()

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var btnRegister: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        authManager = AuthManager(this)
        supabaseManager = SupabaseManager(this)

        initViews()
        setupClickListeners()


        if (authManager.isLoggedIn()) {
            startMainActivity()
        }
    }

    private fun initViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        btnRegister = findViewById(R.id.btnRegister)
    }

    private fun setupClickListeners() {
        btnLogin.setOnClickListener {
            handleLogin()
        }

        btnRegister.setOnClickListener {
            handleRegister()
        }
    }

    private fun handleLogin() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "请填写邮箱和密码", Toast.LENGTH_SHORT).show()
            return
        }

        // 使用协程启动异步任务
        scope.launch {
            val user = supabaseManager.loginUser(email, password)
            if (user != null) {
                authManager.saveCurrentUser(user)
                runOnUiThread {
                    startMainActivity()
                }
            } else {
                runOnUiThread {
                    Toast.makeText(this@LoginActivity, "登录失败，请检查邮箱和密码", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun handleRegister() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "请填写邮箱和密码", Toast.LENGTH_SHORT).show()
            return
        }


        val username = email.substringBefore("@")

        // 使用协程启动异步任务
        scope.launch {
            val success = supabaseManager.registerUser(username, email, password)
            runOnUiThread {
                if (success) {
                    Toast.makeText(this@LoginActivity, "注册成功，请登录", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@LoginActivity, "注册失败，邮箱可能已被使用", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun startMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }
}