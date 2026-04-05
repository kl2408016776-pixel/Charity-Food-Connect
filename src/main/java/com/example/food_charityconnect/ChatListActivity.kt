package com.example.food_charityconnect

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.database.*

class ChatListActivity : AppCompatActivity() {

    private lateinit var rvChatList: RecyclerView
    private lateinit var tvNoChats: TextView
    private lateinit var chatListAdapter: ChatListAdapter
    private val roomList = ArrayList<ChatRoomModel>()
    private lateinit var databaseReference: DatabaseReference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat_list)

        rvChatList = findViewById(R.id.rvChatList)
        tvNoChats = findViewById(R.id.tvNoChats)
        
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentUserId = sharedPref.getString("saved_email", "user_id") ?: "user_id"
        val formattedUserId = currentUserId.replace(".", ",")

        rvChatList.layoutManager = LinearLayoutManager(this)
        chatListAdapter = ChatListAdapter(roomList) { room ->
            val intent = Intent(this, ChatBoxActivity::class.java)
            intent.putExtra("DONATOR_ID", room.partnerId.replace(",", "."))
            startActivity(intent)
        }
        rvChatList.adapter = chatListAdapter

        val databaseUrl = "https://food-charity-connect-default-rtdb.asia-southeast1.firebasedatabase.app"
        databaseReference = FirebaseDatabase.getInstance(databaseUrl).reference.child("Chats")

        // Fetch Room IDs from Realtime Database
        databaseReference.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                roomList.clear()
                for (roomSnapshot in snapshot.children) {
                    val roomId = roomSnapshot.key ?: ""
                    if (roomId.contains(formattedUserId)) {
                        // This room belongs to the current user
                        // RoomID format: room_user1_user2
                        val parts = roomId.replace("room_", "").split("_")
                        if (parts.size == 2) {
                            val partnerId = if (parts[0] == formattedUserId) parts[1] else parts[0]
                            
                            // Get last message preview
                            var lastMsg = "New conversation"
                            for (msgSnapshot in roomSnapshot.children) {
                                val msgObj = msgSnapshot.getValue(MessageModel::class.java)
                                lastMsg = msgObj?.message ?: lastMsg
                            }
                            
                            roomList.add(ChatRoomModel(roomId, partnerId, lastMsg))
                        }
                    }
                }
                
                if (roomList.isEmpty()) {
                    tvNoChats.visibility = View.VISIBLE
                } else {
                    tvNoChats.visibility = View.GONE
                }
                chatListAdapter.notifyDataSetChanged()
            }

            override fun onCancelled(error: DatabaseError) {}
        })

        // Handle Bottom Navigation
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        
        // Dynamically load the correct menu based on role
        val userRole = sharedPref.getString("user_role", "Receiver") 
        if (userRole == "Donator") {
            bottomNav.inflateMenu(R.menu.bottom_nav_menu_donator)
        } else {
            bottomNav.inflateMenu(R.menu.bottom_nav_menu_receiver)
        }

        BadgeUtils.setupChatNotificationBadge(this, bottomNav)
        bottomNav.selectedItemId = R.id.navigation_chatbox
        
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    val dbClass = if (userRole == "Donator") DonatorDashboardActivity::class.java else ReceiverDashboardActivity::class.java
                    startActivity(Intent(this, dbClass))
                    finish()
                    true
                }
                R.id.navigation_search -> {
                    startActivity(Intent(this, SearchActivity::class.java))
                    finish()
                    true
                }
                R.id.navigation_addPost -> {
                    startActivity(Intent(this, AddPostActivity::class.java))
                    finish()
                    true
                }
                R.id.navigation_chatbox -> true
                R.id.navigation_profile -> {
                    val profileClass = if (userRole == "Donator") DonatorProfileActivity::class.java else ReceiverProfileActivity::class.java
                    startActivity(Intent(this, profileClass))
                    finish()
                    true
                }
                else -> false
            }
        }
    }
}
