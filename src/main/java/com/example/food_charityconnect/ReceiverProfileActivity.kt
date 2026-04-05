package com.example.food_charityconnect

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.food_charityconnect.PostAdapter
import com.example.food_charityconnect.PostModel
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.firestore.FirebaseFirestore

class ReceiverProfileActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.receiver_profile_activity)

        // 1. Profile Data Setup
        val tvName = findViewById<TextView>(R.id.tvProfileName)
        val tvEmail = findViewById<TextView>(R.id.tvProfileEmail)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        val btnUserManual = findViewById<Button>(R.id.btnUserManual)

        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val savedName = sharedPref.getString("saved_name", "Receiver")
        val savedEmail = sharedPref.getString("saved_email", "No Email Found")

        tvName.text = savedName
        tvEmail.text = savedEmail

        // User Manual Navigation
        btnUserManual.setOnClickListener {
            startActivity(Intent(this, UserManualActivity::class.java))
        }

        // 2. Logout Logic
        btnLogout.setOnClickListener {
            val editor = sharedPref.edit()
            editor.clear()
            editor.apply()

            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // 3. Activity History Setup
        val rvClaimedItems = findViewById<RecyclerView>(R.id.rvClaimedItems)
        val tvNoActivity = findViewById<TextView>(R.id.tvNoActivity)
        val postList = ArrayList<PostModel>()
        
        rvClaimedItems.layoutManager = LinearLayoutManager(this)
        val postAdapter = PostAdapter(postList, savedEmail ?: "user_id")
        rvClaimedItems.adapter = postAdapter

        val db = FirebaseFirestore.getInstance()
        db.collection("DonationPosts")
            .whereEqualTo("receiverId", savedEmail)
            .addSnapshotListener { snapshots, e ->
                if (e != null) return@addSnapshotListener
                
                postList.clear()
                for (doc in snapshots!!) {
                    val post = doc.toObject(PostModel::class.java)
                    postList.add(post)
                }
                
                if (postList.isEmpty()) {
                    tvNoActivity.visibility = android.view.View.VISIBLE
                } else {
                    tvNoActivity.visibility = android.view.View.GONE
                }
                postAdapter.notifyDataSetChanged()
            }

        // 4. Navigation Logic (This is what was missing!)
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)

        BadgeUtils.setupChatNotificationBadge(this, bottomNav)
        // Set the Profile icon as "selected" so it stays highlighted
        bottomNav.selectedItemId = R.id.navigation_profile

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    val intent = Intent(this, ReceiverDashboardActivity::class.java)
                    startActivity(intent)
                    true // Every branch must return true
                }
                R.id.navigation_search -> {
                    val intent = Intent(this, SearchActivity::class.java)
                    startActivity(intent)
                    true
                }
                R.id.navigation_chatbox -> {
                    val intent = Intent(this, ChatListActivity::class.java)
                    startActivity(intent)
                    true
                }
                R.id.navigation_profile -> {
                    // We are already here, so just return true
                    true
                }
                else -> false
            }
        }
    }
}