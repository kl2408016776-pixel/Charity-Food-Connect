package com.example.food_charityconnect

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RoleActivity : AppCompatActivity() {
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_role)

        val btnDonator = findViewById<Button>(R.id.btnDonator)
        val btnReceiver = findViewById<Button>(R.id.btnReceiver)

        // Get info passed from SignUp
        val name = intent.getStringExtra("USER_NAME") ?: "User"
        val email = auth.currentUser?.email ?: ""
        val uid = auth.currentUser?.uid ?: ""

        btnDonator.setOnClickListener {
            saveUserRole(uid, name, email, "Donator")
        }

        btnReceiver.setOnClickListener {
            saveUserRole(uid, name, email, "Receiver")
        }
    }

    private fun saveUserRole(uid: String, name: String, email: String, role: String) {
        val user = UserModel(uid, name, email, role)

        db.collection("Users").document(uid).set(user)
            .addOnSuccessListener {
                // Save to SharedPreferences
                val sharedPref = getSharedPreferences("UserPrefs", android.content.Context.MODE_PRIVATE)
                val editor = sharedPref.edit()
                editor.putString("saved_name", name)
                editor.putString("saved_email", email)
                editor.putString("user_role", role)
                editor.apply()

                Toast.makeText(this, "Welcome, $name!", Toast.LENGTH_SHORT).show()
                
                val intent = if (role == "Donator") {
                    Intent(this, DonatorDashboardActivity::class.java)
                } else {
                    Intent(this, ReceiverDashboardActivity::class.java)
                }
                startActivity(intent)
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to save profile: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}