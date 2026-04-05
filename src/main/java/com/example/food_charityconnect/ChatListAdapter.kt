package com.example.food_charityconnect

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ChatListAdapter(
    private val roomList: List<ChatRoomModel>,
    private val onItemClick: (ChatRoomModel) -> Unit
) : RecyclerView.Adapter<ChatListAdapter.ChatListViewHolder>() {

    class ChatListViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvRoomName: TextView = itemView.findViewById(R.id.tvRoomName)
        val tvLastMessage: TextView = itemView.findViewById(R.id.tvLastMessage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatListViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_chat_room, parent, false)
        return ChatListViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatListViewHolder, position: Int) {
        val room = roomList[position]
        holder.tvRoomName.text = "Chat with ${room.partnerId}" // Later we can fetch names
        holder.tvLastMessage.text = room.lastMessage ?: "Tap to open chat"

        holder.itemView.setOnClickListener {
            onItemClick(room)
        }
    }

    override fun getItemCount(): Int = roomList.size
}

data class ChatRoomModel(
    val roomId: String = "",
    val partnerId: String = "",
    val lastMessage: String? = ""
)
