package com.example.food_charityconnect

import android.content.Context
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class ChatBoxActivity : AppCompatActivity() {

    // Declare UI elements
    private lateinit var etMessage: EditText
    private lateinit var btnSend: ImageButton
    private lateinit var rvChat: RecyclerView
    private lateinit var tvChatPartner: TextView

    // Declare Adapter and List
    private lateinit var messageAdapter: MessageAdapter
    private lateinit var messageList: ArrayList<MessageModel>

    // Firebase reference declarations
    private lateinit var databaseReference: DatabaseReference
    private var receiverId: String? = null
    private var foodName: String? = null
    private var roomId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat_box)

        // 1. Initialize UI elements
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        tvChatPartner = findViewById(R.id.tvChatPartner)
        rvChat = findViewById(R.id.rvChat)
        val btnBack = findViewById<android.widget.ImageButton>(R.id.btnBack)

        btnBack.setOnClickListener {
            onBackPressed()
        }

        // 2. Get the Current User's Name (The person typing)
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentUserName = sharedPref.getString("saved_name", "Anonymous") ?: "Anonymous"
        val currentUserId = sharedPref.getString("saved_email", "user_id") ?: "user_id"

        // 3. Get the Receiver's details that were passed when "Chat with Donator" was clicked
        receiverId = intent.getStringExtra("DONATOR_ID")
        foodName = intent.getStringExtra("FOOD_NAME")

        // Display who you are talking to at the top
        if (foodName != null) {
            tvChatPartner.text = "Chat about $foodName"
        } else {
            // Fallback if accessed via direct Navigation instead of clicking on a post
            tvChatPartner.text = "Chat" 
        }

        // 4. Create a Unique Chat Room ID!
        // We combine the two user IDs alphabetically so that no matter who initiates the chat, they open the SAME room!
        if (receiverId != null) {
            val userInfos = listOf(currentUserId, receiverId!!).map { it.replace(".", ",") } // Replace dots since FB hates them
            val sortedList = userInfos.sorted()
            roomId = "room_${sortedList[0]}_${sortedList[1]}"
        }

        // 5. Initialize Firebase (Explicitly using your Singapore region URL)
        val databaseUrl = "https://food-charity-connect-default-rtdb.asia-southeast1.firebasedatabase.app"
        databaseReference = FirebaseDatabase.getInstance(databaseUrl).reference

        // 6. Setup RecyclerView
        messageList = ArrayList()
        // Make sure to cleanly cast currentUserId directly whenever used
        messageAdapter = MessageAdapter(messageList, currentUserId)

        val chatLayoutManager = LinearLayoutManager(this)
        chatLayoutManager.stackFromEnd = false // Start from top if few messages
        rvChat.layoutManager = chatLayoutManager
        rvChat.adapter = messageAdapter

        // 7. LISTEN FOR NEW MESSAGES (If a user clicks from Dash, we have a Room ID)
        if (roomId != null) {
            databaseReference.child("Chats").child(roomId!!)
                .addValueEventListener(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        messageList.clear() // Clear the list so we don't duplicate
                        
                        for (postSnapshot in snapshot.children) {
                            val message = postSnapshot.getValue(MessageModel::class.java)
                            if (message != null) {
                                // If the message is incoming and unread, mark it as read
                                if (message.senderId != currentUserId && message.isRead != true) {
                                    postSnapshot.ref.child("isRead").setValue(true)
                                    message.isRead = true
                                }
                                messageList.add(message)
                            }
                        }
                        
                        // Notify the adapter that we got new texts
                        messageAdapter.notifyDataSetChanged()
                        
                        // Scroll nicely down to the bottom
                        if (messageList.isNotEmpty()) {
                            rvChat.scrollToPosition(messageList.size - 1)
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Toast.makeText(this@ChatBoxActivity, "Failed to load chats.", Toast.LENGTH_SHORT).show()
                    }
                })
        }

        // 8. SEND BUTTON LOGIC
        btnSend.setOnClickListener {
            val messageText = etMessage.text.toString().trim()

            if (messageText.isNotEmpty()) {
                val messageObject = MessageModel(
                    message = messageText,
                    senderId = currentUserId,
                    senderName = currentUserName,
                    timestamp = System.currentTimeMillis()
                )

                if (roomId != null) {
                    Toast.makeText(this, "Attempting to send...", Toast.LENGTH_SHORT).show()
                    
                    // PUSH TO FIREBASE! 
                    databaseReference.child("Chats").child(roomId!!)
                        .push()
                        .setValue(messageObject)
                        .addOnSuccessListener {
                            etMessage.setText("")
                            Toast.makeText(this, "Message sent successfully! ✅", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "ERROR: ${e.message}", Toast.LENGTH_LONG).show()
                            android.util.Log.e("ChatError", "Send failed", e)
                        }
                        .addOnCompleteListener { task ->
                            if (!task.isSuccessful) {
                                Toast.makeText(this, "Task incomplete: " + task.exception?.message, Toast.LENGTH_LONG).show()
                            }
                        }
                } else {
                     Toast.makeText(this, "Error: Room ID missing", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this, "Message cannot be empty", Toast.LENGTH_SHORT).show()
            }
        }
    }
}