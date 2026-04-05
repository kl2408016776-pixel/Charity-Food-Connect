package com.example.food_charityconnect

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        /* 
        // 1. AUTO-LOGIN CHECK (Commented out for your presentation!)
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
        if (auth.currentUser != null) {
            // User is already logged in, send them to LoginActivity to handle redirection based on role
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
        */

        val btnGetStarted = findViewById<Button>(R.id.btnGetStarted)
        btnGetStarted.setOnClickListener {
            val intent = Intent(this, SignUpActivity::class.java)
            startActivity(intent)
        }

        val tvLoginLink = findViewById<android.widget.TextView>(R.id.tvLoginLink)
        tvLoginLink.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
        }
    }
}