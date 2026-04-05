package com.example.food_charityconnect

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView

class DonatorProfileActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.donator_profile_activity)

        val tvName = findViewById<TextView>(R.id.tvProfileName)
        val tvEmail = findViewById<TextView>(R.id.tvProfileEmail)
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        val btnUserManual = findViewById<Button>(R.id.btnUserManual)

        // 1. Get the saved Name and Email
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val savedName = sharedPref.getString("saved_name", "Kind Donor")
        val savedEmail = sharedPref.getString("saved_email", "No Email")

        // 2. Display them on the screen
        tvName.text = savedName
        tvEmail.text = savedEmail

        // 3. User Manual Navigation
        btnUserManual.setOnClickListener {
            startActivity(Intent(this, UserManualActivity::class.java))
        }

        // 4. Sign Out Logic
        btnLogout.setOnClickListener {
            // Clear the memory so next user starts fresh
            val editor = sharedPref.edit()
            editor.clear()
            editor.apply()

            // Go back to MainActivity (Get Started screen)
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // 4. Donation History Setup
        val rvContributions = findViewById<RecyclerView>(R.id.rvContributions)
        val tvNoContributions = findViewById<TextView>(R.id.tvNoContributions)
        val postList = ArrayList<PostModel>()
        
        rvContributions.layoutManager = LinearLayoutManager(this)
        val postAdapter = PostAdapter(postList, savedEmail ?: "user_id")
        rvContributions.adapter = postAdapter

        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        db.collection("DonationPosts")
            .whereEqualTo("donatorId", savedEmail)
            .addSnapshotListener { snapshots, e ->
                if (e != null) return@addSnapshotListener
                
                postList.clear()
                for (doc in snapshots!!) {
                    val post = doc.toObject(PostModel::class.java)
                    postList.add(post)
                }
                
                if (postList.isEmpty()) {
                    tvNoContributions.visibility = android.view.View.VISIBLE
                } else {
                    tvNoContributions.visibility = android.view.View.GONE
                }
                postAdapter.notifyDataSetChanged()
            }

        // 5. Navigation Logic
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        
        BadgeUtils.setupChatNotificationBadge(this, bottomNav)
        // Ensure the Profile icon is highlighted when this page opens
        bottomNav.selectedItemId = R.id.navigation_profile

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    // Go to Donator Dashboard instead of Receiver Dashboard
                    val intent = Intent(this, DonatorDashboardActivity::class.java)
                    startActivity(intent)
                    true // Return true to handle the click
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
                R.id.navigation_profile -> true
                else -> false
            }
        }
    }
}