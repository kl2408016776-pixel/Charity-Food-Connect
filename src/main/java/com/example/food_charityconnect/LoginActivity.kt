package com.example.food_charityconnect

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {
    private lateinit var auth: FirebaseAuth
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()

        val etEmail = findViewById<EditText>(R.id.etLoginEmail)
        val etPassword = findViewById<EditText>(R.id.etLoginPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 1. Show feedback that the click worked
            btnLogin.isEnabled = false
            btnLogin.text = "Logging in..."

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    val uid = auth.currentUser?.uid ?: ""
                    checkUserRole(uid)
                }
                .addOnFailureListener {
                    // 2. Reset button if it fails
                    btnLogin.isEnabled = true
                    btnLogin.text = "Login"
                    Toast.makeText(this, "Login Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }


    private fun checkUserRole(uid: String) {
        db.collection("Users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val role = document.getString("role")
                    val name = document.getString("name") ?: "User"
                    val email = document.getString("email") ?: ""

                    // Save to SharedPreferences for legacy compatibility in profiles
                    val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
                    val editor = sharedPref.edit()
                    editor.putString("saved_name", name)
                    editor.putString("saved_email", email)
                    editor.putString("user_role", role)
                    editor.apply()

                    if (role == "Donator") {
                        startActivity(Intent(this, DonatorDashboardActivity::class.java))
                    } else if (role == "Receiver") {
                        startActivity(Intent(this, ReceiverDashboardActivity::class.java))
                    } else {
                        // If no role found, go to Role Selection
                        startActivity(Intent(this, RoleActivity::class.java))
                    }
                    finish()
                } else {
                    // No profile found, force role selection
                    startActivity(Intent(this, RoleActivity::class.java))
                    finish()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error fetching user data", Toast.LENGTH_SHORT).show()
            }
    }
}
