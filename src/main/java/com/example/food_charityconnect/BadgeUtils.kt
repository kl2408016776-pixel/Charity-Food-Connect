package com.example.food_charityconnect

import android.content.Context
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

object BadgeUtils {
    fun setupChatNotificationBadge(context: Context, bottomNav: BottomNavigationView) {
        val sharedPref = context.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val email = sharedPref.getString("saved_email", "") ?: ""
        val formattedEmail = email.replace(".", ",")
        
        val databaseUrl = "https://food-charity-connect-default-rtdb.asia-southeast1.firebasedatabase.app"
        val chatRef = FirebaseDatabase.getInstance(databaseUrl).reference.child("Chats")
        
        chatRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var hasMessages = false
                for (room in snapshot.children) {
                    if (room.key?.contains(formattedEmail) == true) {
                        for (messageSnapshot in room.children) {
                            val msg = messageSnapshot.getValue(MessageModel::class.java)
                            // Strict check for exactly false to ignore legacy (null) messages
                            if (msg != null && msg.senderId != email && msg.isRead == false) {
                                hasMessages = true
                                break
                            }
                        }
                    }
                    if (hasMessages) break
                }
                
                if (hasMessages) {
                    bottomNav.getOrCreateBadge(R.id.navigation_chatbox).apply {
                        isVisible = true
                        backgroundColor = android.graphics.Color.RED
                    }
                } else {
                    bottomNav.removeBadge(R.id.navigation_chatbox)
                }
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }
}
