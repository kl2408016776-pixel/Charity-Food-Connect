package com.example.food_charityconnect

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SignUpActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)

        // Link all UI elements
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val etName = findViewById<EditText>(R.id.etName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)

        btnRegister.setOnClickListener {
            // Get text and remove accidental spaces
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()
            val confirmPass = etConfirmPassword.text.toString().trim()

            // CHECK: All forms must be filled
            if (name.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPass.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // CHECK: Email must contain @gmail.com
            if (!email.endsWith("@gmail.com")) {
                etEmail.error = "Please use a valid @gmail.com address"
                return@setOnClickListener
            }

            // CHECK: Password length (Security best practice)
            if (password.length < 6) {
                etPassword.error = "Password must be at least 6 characters"
                return@setOnClickListener
            }

            // CHECK: Passwords must match
            if (password != confirmPass) {
                etConfirmPassword.error = "Passwords do not match"
                return@setOnClickListener
            }

            // 1. Initialize Firebase Auth
            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()

            // 2. REGISTER IN FIREBASE
            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener {
                    // Get the unique UID
                    val uid = auth.currentUser?.uid ?: ""

                    // For now, save Name and Email locally too, but the real data will be in Firestore soon
                    val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
                    val editor = sharedPref.edit()
                    editor.putString("saved_name", name)
                    editor.putString("saved_email", email)
                    editor.apply()

                    // GO TO ROLE SELECTION and pass the basic info
                    val intent = Intent(this, RoleActivity::class.java)
                    intent.putExtra("USER_NAME", name)
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Registration Failed: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }
}