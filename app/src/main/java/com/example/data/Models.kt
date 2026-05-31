package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val email: String,
    val password: String,
    val phone: String = "",
    val verificationStatus: String = "BASIC", // BASIC, VERIFIED, TRUSTED
    val rating: Float = 5.0f,
    val ratingCount: Int = 1,
    val isBanned: Boolean = false,
    val role: String = "USER", // USER, ADMIN
    val avatarUrl: String = "",
    val verificationSubmitted: Boolean = false,
    val idDocumentName: String = "",
    val selfieImageUri: String = ""
)

@Entity(tableName = "listings")
data class ListingEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val price: Double,
    val category: String,
    val location: String,
    val imageUri: String = "",
    val sellerId: Int,
    val sellerName: String,
    val sellerRating: Float = 5.0f,
    val sellerVerification: String = "BASIC",
    val isFeatured: Boolean = false,
    val isEscrowEligible: Boolean = true,
    val timestamp: Long = System.currentTimeMillis(),
    val aiScamChecked: Boolean = false,
    val aiScamScore: Int = 0, // 0-100 scan score
    val aiScamStatus: String = "PENDING", // SAFE, SUSPICIOUS, HIGH_RISK, PENDING
    val aiScamAnalysis: String = "AI Scam analysis has not been performed on this listing yet."
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val chatId: String, // format "minId_maxId" to query easily
    val senderId: Int,
    val senderName: String,
    val messageText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val mediaType: String = "TEXT", // TEXT, IMAGE, VOICE
    val mediaUri: String = "",
    val scamFlagged: Boolean = false,
    val scamWarning: String = ""
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val listingId: Int,
    val listingTitle: String,
    val buyerId: Int,
    val buyerName: String,
    val sellerId: Int,
    val sellerName: String,
    val amount: Double,
    val fee: Double, // 3% fee
    val escrowStatus: String = "SECURED", // SECURED, RELEASED, REFUNDED, DISPUTED
    val timestamp: Long = System.currentTimeMillis(),
    val disputeReason: String = ""
)
