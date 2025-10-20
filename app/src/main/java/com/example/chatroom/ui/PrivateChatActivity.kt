package com.example.chatroom.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.chatroom.R
import com.example.chatroom.data.Message
import com.example.chatroom.utils.AuthManager
import com.example.chatroom.utils.ChatManager
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PrivateChatActivity : AppCompatActivity() {

    private lateinit var authManager: AuthManager
    private lateinit var chatManager: ChatManager
    private val scope = MainScope()

    private lateinit var tvChatTitle: TextView
    private lateinit var btnBack: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var etMessage: EditText
    private lateinit var btnSend: Button
    private lateinit var btnSendImage: Button

    private lateinit var adapter: MessageAdapter
    private val messages = mutableListOf<Message>()

    private var receiverId: String = ""
    private var receiverName: String = ""
    private var currentUserId: String = ""

    companion object {
        private const val PICK_IMAGE_REQUEST = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_private_chat)

        authManager = AuthManager(this)
        chatManager = ChatManager(this)

        // 获取传递的用户信息
        receiverId = intent.getStringExtra("receiver_id") ?: ""
        receiverName = intent.getStringExtra("receiver_name") ?: ""

        val currentUser = authManager.getCurrentUser()
        currentUserId = currentUser?.id ?: ""

        if (receiverId.isEmpty() || currentUserId.isEmpty()) {
            Toast.makeText(this, "用户信息错误", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        initViews()
        setupRecyclerView()
        setupClickListeners()
        startPrivateMessagePolling()
        loadPrivateMessages()

        // 自动聚焦到输入框
        etMessage.requestFocus()
    }

    private fun initViews() {
        tvChatTitle = findViewById(R.id.tvChatTitle)
        btnBack = findViewById(R.id.btnBack)
        recyclerView = findViewById(R.id.recyclerView)
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        btnSendImage = findViewById(R.id.btnSendImage)

        tvChatTitle.text = "与 $receiverName 私聊"
    }

    private fun setupRecyclerView() {
        val currentUser = authManager.getCurrentUser()
        adapter = MessageAdapter(messages, currentUser?.id ?: "")
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }

        btnSend.setOnClickListener {
            sendMessage()
        }

        btnSendImage.setOnClickListener {
            selectImage()
        }

        // 设置键盘发送按钮监听
        etMessage.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage()
                true
            } else {
                false
            }
        }
    }

    private fun startPrivateMessagePolling() {
        chatManager.onNewPrivateMessages = { newMessages ->
            runOnUiThread {
                adapter.updateMessages(newMessages)
                if (newMessages.isNotEmpty()) {
                    recyclerView.scrollToPosition(newMessages.size - 1)
                }
            }
        }
        chatManager.startPrivateMessagePolling(currentUserId, receiverId)
    }

    private fun loadPrivateMessages() {
        scope.launch {
            val privateMessages = chatManager.supabaseManager.getPrivateMessages(currentUserId, receiverId)
            runOnUiThread {
                if (privateMessages.isNotEmpty()) {
                    adapter.updateMessages(privateMessages)
                    recyclerView.scrollToPosition(privateMessages.size - 1)
                }
            }
        }
    }

    private fun sendMessage() {
        val content = etMessage.text.toString().trim()
        if (content.isEmpty()) return

        scope.launch {
            val success = chatManager.sendPrivateMessage(content, receiverId, receiverName)
            runOnUiThread {
                if (success) {
                    etMessage.text.clear()
                    // 隐藏键盘
                    hideKeyboard()
                } else {
                    Toast.makeText(this@PrivateChatActivity, "发送失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun selectImage() {
        val options = arrayOf(
            "📷 从相册选择图片并上传",
            "🐱 发送测试图片1",
            "🐶 发送测试图片2",
            "🏔️ 发送测试图片3"
        )

        val testImageUrls = listOf(
            "https://images.unsplash.com/photo-1514888286974-6c03e2ca1dba?w=300&h=200&fit=crop",
            "https://images.unsplash.com/photo-1552053831-71594a27632d?w=300&h=200&fit=crop",
            "https://images.unsplash.com/photo-1501854140801-50d01698950b?w=300&h=200&fit=crop"
        )

        val builder = android.app.AlertDialog.Builder(this)
        builder.setTitle("发送图片")
        builder.setItems(options) { dialog, which ->
            when (which) {
                0 -> openGalleryForRealImage()
                1 -> sendTestImage(testImageUrls[0])
                2 -> sendTestImage(testImageUrls[1])
                3 -> sendTestImage(testImageUrls[2])
            }
        }
        builder.show()
    }

    private fun openGalleryForRealImage() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        intent.type = "image/*"
        startActivityForResult(intent, PICK_IMAGE_REQUEST)
    }

    private fun sendTestImage(imageUrl: String) {
        scope.launch {
            val success = chatManager.sendPrivateImage(imageUrl, receiverId, receiverName)
            runOnUiThread {
                if (success) {
                    Toast.makeText(this@PrivateChatActivity, "测试图片发送成功", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@PrivateChatActivity, "测试图片发送失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun uploadAndSendRealImage(imageUri: Uri) {
        scope.launch {
            try {
                runOnUiThread {
                    Toast.makeText(this@PrivateChatActivity, "正在上传图片...", Toast.LENGTH_SHORT).show()
                }

                // 实际上传图片到 Supabase Storage
                val success = chatManager.uploadAndSendPrivateImage(imageUri, receiverId, receiverName)

                runOnUiThread {
                    if (success) {
                        Toast.makeText(this@PrivateChatActivity, "图片上传并发送成功", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@PrivateChatActivity, "图片上传失败", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this@PrivateChatActivity, "图片处理失败: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK) {
            val imageUri = data?.data
            if (imageUri != null) {
                // 使用真实选择的图片进行上传
                uploadAndSendRealImage(imageUri)
            } else {
                Toast.makeText(this, "图片选择失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(etMessage.windowToken, 0)
    }

    override fun onDestroy() {
        super.onDestroy()
        chatManager.stopPrivateMessagePolling()
        scope.cancel()
    }
}