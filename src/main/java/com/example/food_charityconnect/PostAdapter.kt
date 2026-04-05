package com.example.food_charityconnect

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore

class PostAdapter(
    private val postList: List<PostModel>, 
    private val currentUserId: String
) : RecyclerView.Adapter<PostAdapter.PostViewHolder>() {

    class PostViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivPostImage: ImageView = itemView.findViewById(R.id.ivPostImage)
        val tvPostFoodName: TextView = itemView.findViewById(R.id.tvPostFoodName)
        val tvPostExpiry: TextView = itemView.findViewById(R.id.tvPostExpiry)
        val tvPostLocation: TextView = itemView.findViewById(R.id.tvPostLocation)
        val tvPostDescription: TextView = itemView.findViewById(R.id.tvPostDescription)
        val btnChatDonator: Button = itemView.findViewById(R.id.btnChatDonator)
        val tvClaimedOverlay: TextView = itemView.findViewById(R.id.tvClaimedOverlay)
        val layoutDonatorActions: LinearLayout = itemView.findViewById(R.id.layoutDonatorActions)
        val btnClaimPost: Button = itemView.findViewById(R.id.btnClaimPost)
        val btnEditPost: Button = itemView.findViewById(R.id.btnEditPost)
        val btnDeletePost: Button = itemView.findViewById(R.id.btnDeletePost)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.post_item, parent, false)
        return PostViewHolder(view)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        val post = postList[position]
        
        holder.tvPostFoodName.text = post.foodName
        holder.tvPostExpiry.text = "Expiry: ${post.expiryDate}"
        holder.tvPostLocation.text = "Location: ${post.location}"
        holder.tvPostDescription.text = post.description

        // Load the image using Glide
        if (post.imageUrl.isNotEmpty()) {
            Glide.with(holder.itemView.context)
                .load(post.imageUrl)
                .placeholder(R.drawable.ic_launcher_background) // Placeholder while loading
                .into(holder.ivPostImage)
        }

        // Handle Claimed UI State
        if (post.status == "Claimed") {
            holder.tvClaimedOverlay.visibility = View.VISIBLE
            holder.btnChatDonator.visibility = View.GONE
            holder.btnClaimPost.isEnabled = false
            holder.btnClaimPost.text = "Already Claimed"
            holder.btnClaimPost.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#B0BEC5")) // Gray
        } else {
            holder.tvClaimedOverlay.visibility = View.GONE
            holder.btnClaimPost.isEnabled = true
            holder.btnClaimPost.text = "Mark Claimed"
            holder.btnClaimPost.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FF9800")) // Orange
        }

        // Show/Hide buttons based on who is viewing the post
        val sharedPref = holder.itemView.context.getSharedPreferences("UserPrefs", android.content.Context.MODE_PRIVATE)
        val userRole = sharedPref.getString("user_role", "Receiver") ?: "Receiver"

        if (currentUserId == post.donatorId && userRole == "Donator") {
            // This is the Donator viewing their own post
            holder.layoutDonatorActions.visibility = View.VISIBLE
            holder.btnChatDonator.visibility = View.GONE
            holder.btnClaimPost.visibility = View.VISIBLE
            holder.btnDeletePost.visibility = View.VISIBLE
            
            // Hide edit button if already claimed
            if (post.status == "Claimed") {
                holder.btnEditPost.visibility = View.GONE
            } else {
                holder.btnEditPost.visibility = View.VISIBLE
            }
        } else {
            // This is a Receiver OR a Donator viewing someone else's post
            holder.layoutDonatorActions.visibility = View.VISIBLE
            holder.btnDeletePost.visibility = View.GONE
            holder.btnEditPost.visibility = View.GONE
            
            if (post.status == "Claimed" && currentUserId == post.receiverId && userRole == "Receiver") {
                // This is the SPECIFIC receiver who claimed it
                holder.btnClaimPost.visibility = View.VISIBLE
                holder.btnClaimPost.isEnabled = true
                holder.btnClaimPost.text = "Cancel Claim"
                holder.btnClaimPost.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#F44336")) // Red to indicate cancel
            } else if (post.status == "Available") {
                holder.btnClaimPost.visibility = View.VISIBLE
                holder.btnClaimPost.isEnabled = true
                holder.btnClaimPost.text = "Claim This Food"
                holder.btnClaimPost.backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FF9800")) // Orange
                holder.btnChatDonator.visibility = View.VISIBLE
            } else {
                // Claimed by someone else
                holder.btnClaimPost.visibility = View.GONE
                holder.btnChatDonator.visibility = View.GONE
            }
        }

        // Handle Chat Button Click
        holder.btnChatDonator.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, ChatBoxActivity::class.java)
            // Pass the donator's ID and Food Name to the ChatBoxActivity
            intent.putExtra("DONATOR_ID", post.donatorId)
            intent.putExtra("FOOD_NAME", post.foodName)
            context.startActivity(intent)
        }

        // Handle Claim/Cancel Click
        holder.btnClaimPost.setOnClickListener {
            val db = FirebaseFirestore.getInstance()
            val isCancelling = holder.btnClaimPost.text == "Cancel Claim"
            
            val updates = if (isCancelling) {
                mapOf("status" to "Available", "receiverId" to "")
            } else {
                mapOf("status" to "Claimed", "receiverId" to currentUserId)
            }
            
            db.collection("DonationPosts").document(post.postId)
                .update(updates)
                .addOnSuccessListener {
                    val msg = if (isCancelling) "Claim cancelled" else "Food claimed!"
                    Toast.makeText(holder.itemView.context, msg, Toast.LENGTH_SHORT).show()

                    // AUTOMATIC CHAT NOTIFICATION
                    if (currentUserId != post.donatorId) {
                        val sharedPref = holder.itemView.context.getSharedPreferences("UserPrefs", android.content.Context.MODE_PRIVATE)
                        val senderName = sharedPref.getString("saved_name", "Receiver") ?: "Receiver"
                        
                        val user1 = currentUserId.replace(".", ",")
                        val user2 = post.donatorId.replace(".", ",")
                        val sortedIds = listOf(user1, user2).sorted()
                        val roomId = "room_${sortedIds[0]}_${sortedIds[1]}"

                        val autoMessage = MessageModel(
                            message = if (isCancelling) 
                                "❌ I have cancelled the claim for your food: ${post.foodName}. It is available again."
                            else 
                                "🍱 I have just claimed your food post: ${post.foodName}!",
                            senderId = currentUserId,
                            senderName = senderName,
                            timestamp = System.currentTimeMillis()
                        )

                        val rtdbUrl = "https://food-charity-connect-default-rtdb.asia-southeast1.firebasedatabase.app"
                        val rtdb = com.google.firebase.database.FirebaseDatabase.getInstance(rtdbUrl).reference
                        rtdb.child("Chats").child(roomId).push().setValue(autoMessage)
                    }
                }
        }

        // Handle Edit Post Click
        holder.btnEditPost.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, AddPostActivity::class.java)
            intent.putExtra("EDIT_MODE", true)
            intent.putExtra("POST_ID", post.postId)
            intent.putExtra("FOOD_NAME", post.foodName)
            intent.putExtra("EXPIRY_DATE", post.expiryDate)
            intent.putExtra("LOCATION", post.location)
            intent.putExtra("DESCRIPTION", post.description)
            intent.putExtra("IMAGE_URL", post.imageUrl)
            context.startActivity(intent)
        }

        // Handle Delete Post Click
        holder.btnDeletePost.setOnClickListener {
            val db = FirebaseFirestore.getInstance()
            db.collection("DonationPosts").document(post.postId)
                .delete()
                .addOnSuccessListener {
                    Toast.makeText(holder.itemView.context, "Post deleted", Toast.LENGTH_SHORT).show()
                }
        }
    }

    override fun getItemCount(): Int {
        return postList.size
    }
}
