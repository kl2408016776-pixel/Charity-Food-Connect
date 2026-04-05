package com.example.food_charityconnect

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class DonatorDashboardActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var postAdapter: PostAdapter
    private val postList = ArrayList<PostModel>()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.donator_dashboard_activity)
        
        // 1. Get the Current User's ID
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentUserId = sharedPref.getString("saved_email", "user_id") ?: "user_id"

        // Setup RecyclerView
        recyclerView = findViewById(R.id.rvDonatorPosts)
        recyclerView.layoutManager = LinearLayoutManager(this)
        postAdapter = PostAdapter(postList, currentUserId)
        recyclerView.adapter = postAdapter

        // Fetch Data from Firebase
        fetchPosts()

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)

        bottomNav.selectedItemId = R.id.navigation_home
        
        BadgeUtils.setupChatNotificationBadge(this, bottomNav)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    // Already here
                    true
                }
                R.id.navigation_addPost -> {
                    val intent = Intent(this, AddPostActivity::class.java)
                    startActivity(intent)
                    true
                }
                R.id.navigation_chatbox -> {
                    val intent = Intent(this, ChatListActivity::class.java)
                    startActivity(intent)
                    true
                }
                R.id.navigation_profile -> {
                    val intent = Intent(this, DonatorProfileActivity::class.java)
                    startActivity(intent)
                    true
                }
                else -> false
            }
        }
    }

    private fun fetchPosts() {
        // Listen to the "DonationPosts" collection in real-time
        db.collection("DonationPosts")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.w("DonatorDashboard", "Listen failed.", e)
                    return@addSnapshotListener
                }

                postList.clear() // Clear old data
                for (doc in snapshots!!) {
                    // Convert database data back to our PostModel object
                    val post = doc.toObject(PostModel::class.java)
                    postList.add(post)
                }

                // Tell the adapter that data has changed so it refreshes the screen
                postAdapter.notifyDataSetChanged()
            }
    }

}