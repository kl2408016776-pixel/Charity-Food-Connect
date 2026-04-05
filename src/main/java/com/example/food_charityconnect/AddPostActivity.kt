package com.example.food_charityconnect

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.util.UUID

class AddPostActivity : AppCompatActivity() {

    // Declare the views
    private lateinit var ivFoodPhoto: ImageView
    private lateinit var cvSelectImage: androidx.cardview.widget.CardView
    private lateinit var etFoodName: EditText
    private lateinit var etExpiryDate: EditText
    private lateinit var etLocation: EditText
    private lateinit var etDescription: EditText
    private lateinit var btnSubmitPost: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var tvUploadPlaceholder: TextView

    private var selectedImageUri: Uri? = null
    private var isEditMode = false
    private var existingPostId: String? = null
    private var existingImageUrl: String? = null
    
    // Cloudinary setup
    private val cloudName = "daxji3xwg"
    private val uploadPreset = "food_preset"

    private val pickImageLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            ivFoodPhoto.setImageURI(selectedImageUri)
            ivFoodPhoto.scaleType = ImageView.ScaleType.CENTER_CROP
            tvUploadPlaceholder.visibility = View.GONE
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.add_post_activity)

        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)

        try {
            val config = mapOf("cloud_name" to cloudName, "secure" to true)
            com.cloudinary.android.MediaManager.init(this, config)
        } catch (e: Exception) {}

        ivFoodPhoto = findViewById(R.id.ivFoodPhoto)
        cvSelectImage = findViewById(R.id.cvSelectImage)
        etFoodName = findViewById(R.id.etFoodName)
        etExpiryDate = findViewById(R.id.etExpiryDate)
        etLocation = findViewById(R.id.etLocation)
        etDescription = findViewById(R.id.etDescription)
        btnSubmitPost = findViewById(R.id.btnSubmitPost)
        progressBar = findViewById(R.id.progressBar)
        tvUploadPlaceholder = findViewById(R.id.tvUploadPlaceholder)

        // CHECK FOR EDIT MODE
        isEditMode = intent.getBooleanExtra("EDIT_MODE", false)
        if (isEditMode) {
            existingPostId = intent.getStringExtra("POST_ID")
            existingImageUrl = intent.getStringExtra("IMAGE_URL")
            
            etFoodName.setText(intent.getStringExtra("FOOD_NAME"))
            etExpiryDate.setText(intent.getStringExtra("EXPIRY_DATE"))
            etLocation.setText(intent.getStringExtra("LOCATION"))
            etDescription.setText(intent.getStringExtra("DESCRIPTION"))
            
            btnSubmitPost.text = "Update Post"
            tvUploadPlaceholder.visibility = View.GONE
            
            if (!existingImageUrl.isNullOrEmpty()) {
                com.bumptech.glide.Glide.with(this)
                    .load(existingImageUrl)
                    .centerCrop()
                    .into(ivFoodPhoto)
            }
        }
        
        cvSelectImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        btnSubmitPost.setOnClickListener {
            shareDonation()
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        val userRole = sharedPref.getString("user_role", "Receiver") ?: "Receiver"

        // Dynamically load the correct menu
        bottomNav.menu.clear()
        if (userRole == "Donator") {
            bottomNav.inflateMenu(R.menu.bottom_nav_menu_donator)
            bottomNav.selectedItemId = R.id.navigation_addPost
        } else {
            bottomNav.inflateMenu(R.menu.bottom_nav_menu_receiver)
            bottomNav.selectedItemId = R.id.navigation_home // Highlight Home for Receiver
        }

        BadgeUtils.setupChatNotificationBadge(this, bottomNav)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    val intent = if (userRole == "Donator") {
                        Intent(this, DonatorDashboardActivity::class.java)
                    } else {
                        Intent(this, ReceiverDashboardActivity::class.java)
                    }
                    startActivity(intent)
                    finish()
                    true
                }
                R.id.navigation_search -> {
                    startActivity(Intent(this, SearchActivity::class.java))
                    finish()
                    true
                }
                R.id.navigation_addPost -> true
                R.id.navigation_chatbox -> {
                    startActivity(Intent(this, ChatListActivity::class.java))
                    finish()
                    true
                }
                R.id.navigation_profile -> {
                    val intent = if (userRole == "Donator") {
                        Intent(this, DonatorProfileActivity::class.java)
                    } else {
                        Intent(this, ReceiverProfileActivity::class.java)
                    }
                    startActivity(intent)
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun shareDonation() {
        val foodName = etFoodName.text.toString().trim()
        val expiryDate = etExpiryDate.text.toString().trim()
        val location = etLocation.text.toString().trim()
        val description = etDescription.text.toString().trim()

        if (!isEditMode && selectedImageUri == null) {
            Toast.makeText(this, "Please select a photo first", Toast.LENGTH_SHORT).show()
            return
        }

        if (foodName.isEmpty() || expiryDate.isEmpty() || location.isEmpty()) {
            Toast.makeText(this, "Please fill in all mandatory fields", Toast.LENGTH_SHORT).show()
            return
        }

        btnSubmitPost.isEnabled = false
        btnSubmitPost.text = if (isEditMode) "Updating..." else "Uploading..."
        progressBar.visibility = View.VISIBLE

        if (selectedImageUri != null) {
            // Upload New Image
            com.cloudinary.android.MediaManager.get().upload(selectedImageUri)
                .unsigned(uploadPreset)
                .option("resource_type", "image")
                .callback(object : com.cloudinary.android.callback.UploadCallback {
                    override fun onStart(requestId: String) {}
                    override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {}
                    override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                        val imageUrl = resultData["secure_url"] as String
                        saveDataToFirestore(foodName, expiryDate, location, description, imageUrl)
                    }
                    override fun onError(requestId: String, error: com.cloudinary.android.callback.ErrorInfo) {
                        Toast.makeText(this@AddPostActivity, "Upload Failed: ${error.description}", Toast.LENGTH_SHORT).show()
                        btnSubmitPost.isEnabled = true
                        btnSubmitPost.text = if (isEditMode) "Update Post" else "Share Donation"
                        progressBar.visibility = View.GONE
                    }
                    override fun onReschedule(requestId: String, error: com.cloudinary.android.callback.ErrorInfo) {}
                })
                .dispatch()
        } else {
            // Use Existing Image (Edit Mode only)
            saveDataToFirestore(foodName, expiryDate, location, description, existingImageUrl ?: "")
        }
    }

    private fun saveDataToFirestore(foodName: String, expiryDate: String, location: String, description: String, imageUrl: String) {
        val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        val postId = if (isEditMode) existingPostId!! else firestore.collection("DonationPosts").document().id

        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val currentUserId = sharedPref.getString("saved_email", "user@gmail.com") ?: "user@gmail.com"

        val postMap = mutableMapOf<String, Any>(
            "postId" to postId,
            "donatorId" to currentUserId,
            "foodName" to foodName,
            "expiryDate" to expiryDate,
            "location" to location,
            "description" to description,
            "imageUrl" to imageUrl
        )
        
        // Refresh timestamp so updated posts move to the top
        postMap["timestamp"] = System.currentTimeMillis()
        
        // Only set status for new posts
        if (!isEditMode) {
            postMap["status"] = "Available"
        }

        val docRef = firestore.collection("DonationPosts").document(postId)
        val task = if (isEditMode) docRef.update(postMap) else docRef.set(postMap)

        task.addOnSuccessListener {
            Toast.makeText(this, if (isEditMode) "Post Updated!" else "Donation Shared Successfully!", Toast.LENGTH_LONG).show()
            val intent = Intent(this, DonatorDashboardActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(intent)
            finish()
        }
        .addOnFailureListener { e ->
            Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
            btnSubmitPost.isEnabled = true
            btnSubmitPost.text = if (isEditMode) "Update Post" else "Share Donation"
            progressBar.visibility = View.GONE
        }
    }
}
