package com.example.food_charityconnect

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.firestore.FirebaseFirestore

class SearchActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var postAdapter: PostAdapter
    private val allPosts = ArrayList<PostModel>()
    private val filteredList = ArrayList<PostModel>()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var layoutPlaceholder: LinearLayout
    private lateinit var tvNoResults: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        // 1. Get currentUserId for the Adapter logic
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentUserId = sharedPref.getString("saved_email", "user_id") ?: "user_id"

        // 2. Initialize Views
        layoutPlaceholder = findViewById(R.id.layoutPlaceholder)
        tvNoResults = findViewById(R.id.tvNoResults)
        val etSearchInput = findViewById<EditText>(R.id.etSearchInput)
        
        recyclerView = findViewById(R.id.rvSearchResults)
        recyclerView.layoutManager = LinearLayoutManager(this)
        postAdapter = PostAdapter(filteredList, currentUserId)
        recyclerView.adapter = postAdapter

        // 3. Pre-fetch ALL available food from Firebase
        fetchAllAvailableFood()

        // 4. Live Search Listener (TextWatcher)
        etSearchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s.toString().trim().lowercase()
                filterFood(query)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        
        // Dynamically load the correct menu based on role
        val userRole = sharedPref.getString("user_role", "Receiver") 
        if (userRole == "Donator") {
            bottomNav.inflateMenu(R.menu.bottom_nav_menu_donator)
        } else {
            bottomNav.inflateMenu(R.menu.bottom_nav_menu_receiver)
        }

        BadgeUtils.setupChatNotificationBadge(this, bottomNav)
        bottomNav.selectedItemId = R.id.navigation_search // Highlight the Search icon

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    val dbClass = if (userRole == "Donator") DonatorDashboardActivity::class.java else ReceiverDashboardActivity::class.java
                    startActivity(Intent(this, dbClass))
                    finish()
                    true
                }
                R.id.navigation_chatbox -> {
                    startActivity(Intent(this, ChatListActivity::class.java))
                    finish()
                    true
                }
                R.id.navigation_profile -> {
                    val profileClass = if (userRole == "Donator") DonatorProfileActivity::class.java else ReceiverProfileActivity::class.java
                    startActivity(Intent(this, profileClass))
                    finish()
                    true
                }
                R.id.navigation_addPost -> {
                    startActivity(Intent(this, AddPostActivity::class.java))
                    finish()
                    true
                }
                R.id.navigation_search -> true
                else -> false
            }
        }
    }

    private fun fetchAllAvailableFood() {
        // Fetch only "Available" posts to keep search relevant
        db.collection("DonationPosts")
            .whereEqualTo("status", "Available")
            .get()
            .addOnSuccessListener { snapshots ->
                allPosts.clear()
                for (doc in snapshots) {
                    val post = doc.toObject(PostModel::class.java)
                    allPosts.add(post)
                }
                // Sort locally by timestamp (newest first) to avoid needing a Firestore composite index
                allPosts.sortByDescending { it.timestamp }
            }
    }

    private fun filterFood(query: String) {
        filteredList.clear()

        if (query.isEmpty()) {
            // Show placeholder if search box is empty
            layoutPlaceholder.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
            tvNoResults.visibility = View.GONE
        } else {
            // Filter the list based on name, description, OR location
            for (post in allPosts) {
                if (post.foodName.lowercase().contains(query) || 
                    post.description.lowercase().contains(query) ||
                    post.location.lowercase().contains(query)) {
                    filteredList.add(post)
                }
            }

            // UI Switching
            layoutPlaceholder.visibility = View.GONE
            if (filteredList.isEmpty()) {
                recyclerView.visibility = View.GONE
                tvNoResults.visibility = View.VISIBLE
            } else {
                recyclerView.visibility = View.VISIBLE
                tvNoResults.visibility = View.GONE
            }
        }
        
        postAdapter.notifyDataSetChanged()
    }
}