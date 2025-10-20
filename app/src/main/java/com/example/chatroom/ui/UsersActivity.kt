package com.example.chatroom.ui

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatroom.R
import com.example.chatroom.data.User
import com.example.chatroom.utils.AuthManager
import com.example.chatroom.utils.SupabaseManager
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class UsersActivity : AppCompatActivity() {

    private lateinit var authManager: AuthManager
    private lateinit var supabaseManager: SupabaseManager
    private val scope = MainScope()

    private lateinit var recyclerView: RecyclerView
    private lateinit var btnBack: Button

    private lateinit var adapter: UserAdapter
    private val users = mutableListOf<User>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_users)

        Log.d("UsersActivity", "onCreate started")

        try {
            authManager = AuthManager(this)
            supabaseManager = SupabaseManager(this)

            initViews()
            setupRecyclerView()
            loadUsers()
        } catch (e: Exception) {
            Log.e("UsersActivity", "onCreate错误: ${e.message}", e)
            Toast.makeText(this, "初始化失败", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun initViews() {
        Log.d("UsersActivity", "初始化视图")

        recyclerView = findViewById(R.id.recyclerView)
        btnBack = findViewById(R.id.btnBack)

        btnBack.setOnClickListener {
            finish()
        }

        Log.d("UsersActivity", "视图初始化成功")
    }

    private fun setupRecyclerView() {
        Log.d("UsersActivity", "设置RecyclerView")

        adapter = UserAdapter(users) { user ->

            val intent = Intent(this, PrivateChatActivity::class.java).apply {
                putExtra("receiver_id", user.id)
                putExtra("receiver_name", user.username)
            }
            startActivity(intent)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        Log.d("UsersActivity", "RecyclerView设置完成")
    }

    private fun loadUsers() {
        Log.d("UsersActivity", "加载用户")

        scope.launch {
            try {
                val allUsers = supabaseManager.getAllUsers()
                val currentUser = authManager.getCurrentUser()

                Log.d("UsersActivity", "从服务器加载了 ${allUsers.size} 个用户")
                Log.d("UsersActivity", "当前用户: ${currentUser?.username}")


                val otherUsers = allUsers.filter { it.id != currentUser?.id }

                Log.d("UsersActivity", "过滤后剩下 ${otherUsers.size} 个其他用户")

                runOnUiThread {
                    users.clear()
                    users.addAll(otherUsers)
                    adapter.notifyDataSetChanged()
                    Log.d("UsersActivity", "适配器更新了 ${users.size} 个用户")

                    if (otherUsers.isEmpty()) {
                        Toast.makeText(this@UsersActivity, "没有其他用户", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("UsersActivity", "加载用户错误: ${e.message}", e)
                runOnUiThread {
                    Toast.makeText(this@UsersActivity, "加载用户失败: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
        Log.d("UsersActivity", "onDestroy")
    }
}