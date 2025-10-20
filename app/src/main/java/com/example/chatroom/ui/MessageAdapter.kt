package com.example.chatroom.ui

import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.setPadding
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.chatroom.R
import com.example.chatroom.data.Message

class MessageAdapter(
    private val messages: MutableList<Message>,
    private val currentUserId: String
) : RecyclerView.Adapter<MessageAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val messageContainer: LinearLayout = view.findViewById(R.id.messageContainer)
        val tvSender: TextView = view.findViewById(R.id.tvSender)
        val tvContent: TextView = view.findViewById(R.id.tvContent)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
        val ivImage: ImageView = view.findViewById(R.id.ivImage)
        val contentContainer: LinearLayout = view.findViewById(R.id.contentContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_message, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val message = messages[position]
        val isCurrentUser = message.senderId == currentUserId


        holder.tvSender.text = if (isCurrentUser) "我" else message.senderName
        holder.tvTime.text = formatTime(message.timestamp)


        if (message.messageType == "image" && message.imageUrl.isNotEmpty()) {

            holder.tvContent.visibility = View.GONE
            holder.ivImage.visibility = View.VISIBLE


            holder.ivImage.load(message.imageUrl) {
                placeholder(R.drawable.ic_image_placeholder)
                error(R.drawable.ic_error)
                size(400, 300)
            }
        } else {

            holder.tvContent.visibility = View.VISIBLE
            holder.ivImage.visibility = View.GONE
            holder.tvContent.text = message.content
        }


        if (isCurrentUser) {

            holder.messageContainer.gravity = android.view.Gravity.END
            holder.contentContainer.setBackgroundResource(R.drawable.message_bubble_me)
            holder.tvSender.text = "我"
        } else {

            holder.messageContainer.gravity = android.view.Gravity.START
            holder.contentContainer.setBackgroundResource(R.drawable.message_bubble_other)
            holder.tvSender.text = message.senderName
        }
    }

    override fun getItemCount() = messages.size

    fun updateMessages(newMessages: List<Message>) {
        messages.clear()
        messages.addAll(newMessages)
        notifyDataSetChanged()
    }

    private fun formatTime(timestamp: String): String {
        return try {
            val time = timestamp.toLong()
            DateFormat.format("HH:mm", time).toString()
        } catch (e: Exception) {
            ""
        }
    }
}