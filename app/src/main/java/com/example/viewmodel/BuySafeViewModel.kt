package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class BuySafeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BuySafeRepository
    init {
        val database = BuySafeDatabase.getDatabase(application)
        repository = BuySafeRepository(database)
    }

    // --- Authentication State ---
    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    // --- Active UI Selection States ---
    private val _selectedListing = MutableStateFlow<ListingEntity?>(null)
    val selectedListing: StateFlow<ListingEntity?> = _selectedListing.asStateFlow()

    private val _activeChatPartner = MutableStateFlow<UserEntity?>(null)
    val activeChatPartner: StateFlow<UserEntity?> = _activeChatPartner.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    // --- Data Flows (Exposed directly to Compose UI) ---
    val allListings: StateFlow<List<ListingEntity>> = repository.allListings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allUsers: StateFlow<List<UserEntity>> = repository.allUsers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<TransactionEntity>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMessages: StateFlow<List<MessageEntity>> = repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Message flow based on active chatId selector
    val activeChatMessages: StateFlow<List<MessageEntity>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId != null) {
                repository.getMessagesForChat(chatId)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Search & Filters ---
    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("All")

    val filteredListings: StateFlow<List<ListingEntity>> = combine(
        allListings,
        searchQuery,
        selectedCategory
    ) { listings, query, category ->
        listings.filter { item ->
            val matchQuery = item.title.lowercase().contains(query.lowercase()) ||
                             item.description.lowercase().contains(query.lowercase()) ||
                             item.location.lowercase().contains(query.lowercase())
            val matchCategory = category == "All" || item.category == category
            matchQuery && matchCategory
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Automatically preheat repository default safe data if database is empty
        viewModelScope.launch {
            repository.allUsers.first().let { users ->
                if (users.isEmpty()) {
                    seedInitialData()
                }
            }
        }
    }

    // --- Authentication Actions ---
    fun login(email: String, username: String) {
        viewModelScope.launch {
            _authError.value = null
            val existing = repository.getUserByEmail(email)
            if (existing != null) {
                if (existing.isBanned) {
                    _authError.value = "This account has been banned due to security alerts."
                } else {
                    _currentUser.value = existing
                }
            } else {
                // Auto register
                val name = if (username.isNotBlank()) username else email.substringBefore("@")
                val isFirstAdmin = email.lowercase().contains("admin") || email == "zylanxbillionaire@gmail.com"
                val newUser = UserEntity(
                    name = name,
                    email = email,
                    password = "password",
                    verificationStatus = if (isFirstAdmin) "TRUSTED" else "BASIC",
                    role = if (isFirstAdmin) "ADMIN" else "USER"
                )
                val idLong = repository.insertUser(newUser)
                _currentUser.value = newUser.copy(id = idLong.toInt())
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _activeChatPartner.value = null
        _activeChatId.value = null
        _selectedListing.value = null
    }

    // --- User Verification Submission ---
    fun submitVerification(docName: String, selfieUri: String) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            val updated = user.copy(
                verificationSubmitted = true,
                idDocumentName = docName,
                selfieImageUri = selfieUri
            )
            repository.updateUser(updated)
            _currentUser.value = updated
        }
    }

    // --- Listing Upload (with AI Scam Scanning!) ---
    fun uploadListing(
        title: String,
        description: String,
        price: Double,
        category: String,
        location: String,
        imageUri: String,
        onComplete: () -> Unit
    ) {
        val user = _currentUser.value ?: return
        viewModelScope.launch {
            // First save listing as pending scan
            val newListing = ListingEntity(
                title = title,
                description = description,
                price = price,
                category = category,
                location = location,
                imageUri = imageUri,
                sellerId = user.id,
                sellerName = user.name,
                sellerRating = user.rating,
                sellerVerification = user.verificationStatus,
                aiScamStatus = "PENDING"
            )
            val listingId = repository.insertListing(newListing)
            
            // Asynchronously run Gemini AI scan to detect scams & fraud!
            viewModelScope.launch {
                val scanResult = GeminiScamScanner.scanListing(
                    title = title,
                    description = description,
                    price = price,
                    location = location,
                    category = category
                )
                val activeListing = repository.getListingById(listingId.toInt())
                if (activeListing != null) {
                    val updatedListing = activeListing.copy(
                        aiScamChecked = true,
                        aiScamScore = scanResult.scamScore,
                        aiScamStatus = scanResult.status,
                        aiScamAnalysis = scanResult.analysis
                    )
                    repository.updateListing(updatedListing)
                }
            }
            onComplete()
        }
    }

    // --- Chat Room Management ---
    fun enterChatWith(partner: UserEntity?) {
        _activeChatPartner.value = partner
        val me = _currentUser.value
        if (me != null && partner != null) {
            val ids = listOf(me.id, partner.id).sorted()
            _activeChatId.value = "${ids[0]}_${ids[1]}"
        } else {
            _activeChatId.value = null
        }
    }

    fun selectListingForDetail(listing: ListingEntity?) {
        _selectedListing.value = listing
    }

    // --- Sending Messages (With background Gemini Scam scanning) ---
    fun sendChatMessage(text: String, mediaType: String = "TEXT", mediaUri: String = "") {
        val me = _currentUser.value ?: return
        val partner = _activeChatPartner.value ?: return
        val chatId = _activeChatId.value ?: return

        viewModelScope.launch {
            val message = MessageEntity(
                chatId = chatId,
                senderId = me.id,
                senderName = me.name,
                messageText = text,
                mediaType = mediaType,
                mediaUri = mediaUri,
                scamFlagged = false
            )
            val messageId = repository.insertMessage(message)

            // Trigger AI Scan for every outbound chat message to warn user!
            if (mediaType == "TEXT" && text.isNotBlank()) {
                viewModelScope.launch {
                    val analysis = GeminiScamScanner.scanChatMessage(text)
                    if (analysis.scamFlagged) {
                        repository.updateMessageScamStatus(
                            id = messageId.toInt(),
                            flagged = true,
                            warning = analysis.warning
                        )
                    }
                }
            }
        }
    }

    // --- Escrow Payment Flow (BUY SAFE Model) ---
    fun initiateEscrowPurchase(listing: ListingEntity, onComplete: () -> Unit) {
        val me = _currentUser.value ?: return
        viewModelScope.launch {
            val fee = listing.price * 0.03
            val transaction = TransactionEntity(
                listingId = listing.id,
                listingTitle = listing.title,
                buyerId = me.id,
                buyerName = me.name,
                sellerId = listing.sellerId,
                sellerName = listing.sellerName,
                amount = listing.price,
                fee = fee,
                escrowStatus = "SECURED" // held inside BuySafe Trust escrow
            )
            repository.insertTransaction(transaction)
            
            // Mark the listing as sold (or remove it, but let's keep details)
            repository.deleteListing(listing.id)
            onComplete()
        }
    }

    fun confirmEscrowRelease(transaction: TransactionEntity) {
        viewModelScope.launch {
            val updated = transaction.copy(escrowStatus = "RELEASED")
            repository.updateTransaction(updated)
            // Seller obtains trust ratings increments
            val seller = repository.getUserById(transaction.sellerId)
            if (seller != null) {
                val newCount = seller.ratingCount + 1
                val newRating = ((seller.rating * seller.ratingCount) + 5.0f) / newCount // add 5-start rating for successful sale
                repository.updateUser(seller.copy(
                    rating = newRating,
                    ratingCount = newCount,
                    verificationStatus = if (newCount >= 3 && seller.verificationStatus == "VERIFIED") "TRUSTED" else seller.verificationStatus
                ))
            }
        }
    }

    fun refundEscrow(transaction: TransactionEntity) {
        viewModelScope.launch {
            val updated = transaction.copy(escrowStatus = "REFUNDED")
            repository.updateTransaction(updated)
        }
    }

    fun submitDispute(transaction: TransactionEntity, reason: String) {
        viewModelScope.launch {
            val updated = transaction.copy(escrowStatus = "DISPUTED", disputeReason = reason)
            repository.updateTransaction(updated)
        }
    }

    // --- Admin Dashboard Operations ---
    fun adminBanUser(userId: Int) {
        viewModelScope.launch {
            val user = repository.getUserById(userId)
            if (user != null) {
                repository.updateUser(user.copy(isBanned = true))
                // Delete user's active listings immediately to protect community
                val sellerListings = allListings.value.filter { it.sellerId == userId }
                for (item in sellerListings) {
                    repository.deleteListing(item.id)
                }
            }
        }
    }

    fun adminUnbanUser(userId: Int) {
        viewModelScope.launch {
            val user = repository.getUserById(userId)
            if (user != null) {
                repository.updateUser(user.copy(isBanned = false))
            }
        }
    }

    fun adminApproveVerification(userId: Int) {
        viewModelScope.launch {
            val user = repository.getUserById(userId)
            if (user != null) {
                repository.updateUser(user.copy(
                    verificationStatus = "VERIFIED",
                    verificationSubmitted = false
                ))
            }
        }
    }

    fun adminDeclineVerification(userId: Int) {
        viewModelScope.launch {
            val user = repository.getUserById(userId)
            if (user != null) {
                repository.updateUser(user.copy(
                    verificationStatus = "BASIC",
                    verificationSubmitted = false,
                    idDocumentName = "",
                    selfieImageUri = ""
                ))
            }
        }
    }

    // --- AI Manual Re-Scan (from listings detail/admin panels) ---
    fun adminScanListingAI(listing: ListingEntity) {
        viewModelScope.launch {
            val scanResult = GeminiScamScanner.scanListing(
                title = listing.title,
                description = listing.description,
                price = listing.price,
                location = listing.location,
                category = listing.category
            )
            repository.updateListing(listing.copy(
                aiScamChecked = true,
                aiScamScore = scanResult.scamScore,
                aiScamStatus = scanResult.status,
                aiScamAnalysis = scanResult.analysis
            ))
            // If scanning detail was selected, update detail selector state
            if (_selectedListing.value?.id == listing.id) {
                _selectedListing.value = repository.getListingById(listing.id)?.copy(
                    aiScamChecked = true,
                    aiScamScore = scanResult.scamScore,
                    aiScamStatus = scanResult.status,
                    aiScamAnalysis = scanResult.analysis
                )
            }
        }
    }

    // --- Seeding Default South African Scenarios ---
    private suspend fun seedInitialData() {
        // 1. Create default profiles
        val adminId = repository.insertUser(UserEntity(
            name = "Thabo Admin",
            email = "admin@buysafe.co.za",
            password = "password",
            verificationStatus = "TRUSTED",
            phone = "+27 82 123 4567",
            role = "ADMIN"
        )).toInt()

        val trustedId = repository.insertUser(UserEntity(
            name = "Sarah's Furnitures",
            email = "sarah.furnitures@gmail.com",
            password = "password",
            verificationStatus = "TRUSTED",
            phone = "+27 71 454 9901",
            rating = 4.9f,
            ratingCount = 8
        )).toInt()

        val verifiedId = repository.insertUser(UserEntity(
            name = "Johan Cars",
            email = "johan.cars@outlook.com",
            password = "password",
            verificationStatus = "VERIFIED",
            phone = "+27 63 948 2381",
            rating = 4.3f,
            ratingCount = 3
        )).toInt()

        val scamUserId = repository.insertUser(UserEntity(
            name = "QuickDeals99",
            email = "quickdeals@gmail.com",
            password = "password",
            verificationStatus = "BASIC",
            phone = "Anonymous",
            rating = 2.1f,
            ratingCount = 1
        )).toInt()

        // 2. Initial Listings
        repository.insertListing(ListingEntity(
            title = "Modern Lounge Sofa Set (Mint Condition)",
            description = "Gently used modern grey lounge sofa. Moving out and must sell quickly. Cash or escrow accepted. Viewing available in Johannesburg north.",
            price = 6500.00,
            category = "Furniture",
            location = "Sandton, JHB",
            sellerId = trustedId,
            sellerName = "Sarah's Furnitures",
            sellerRating = 4.9f,
            sellerVerification = "TRUSTED",
            isFeatured = true,
            aiScamChecked = true,
            aiScamScore = 8,
            aiScamStatus = "SAFE",
            aiScamAnalysis = "Fair pricing. Seller is heavily verified. Sandton safe viewing location confirms safety indicators."
        ))

        repository.insertListing(ListingEntity(
            title = "iPhone 15 Pro Max 256GB - URGENT!!",
            description = "iPhone 15 Pro Max brand new, sealed in box. Won it in a raffle. Will sell today for R2500 only!! Do not waste time. Direct cash deposit. Text me on Whatsapp right now.",
            price = 2500.00,
            category = "Electronics",
            location = "Kempton Park",
            sellerId = scamUserId,
            sellerName = "QuickDeals99",
            sellerRating = 2.1f,
            sellerVerification = "BASIC",
            isFeatured = false,
            aiScamChecked = true,
            aiScamScore = 96,
            aiScamStatus = "HIGH_RISK",
            aiScamAnalysis = "SCAM WARNING: Selling an iPhone 15 Pro Max at R2500 (standard is R20000+) is an extreme pricing variance anomaly. High risk of deposit scams."
        ))

        repository.insertListing(ListingEntity(
            title = "2018 Toyota Hilux 2.8 GD-6 Double Cab",
            description = "Excellent condition. Low millage 98000km, full service history, single owner, no accident history. Buy Safely via Escrow directly inside the app to reserve.",
            price = 145000.00,
            category = "Vehicles",
            location = "Cape Town, WC",
            sellerId = verifiedId,
            sellerName = "Johan Cars",
            sellerRating = 4.3f,
            sellerVerification = "VERIFIED",
            isFeatured = true,
            aiScamChecked = true,
            aiScamScore = 15,
            aiScamStatus = "SAFE",
            aiScamAnalysis = "Price aligns with standard South African market valuations. Seller holds a verified profile."
        ))

        repository.insertListing(ListingEntity(
            title = "PlayStation 5 Console + 2 Controllers",
            description = "Selling PS5 Disc Edition with 2 DualSense controllers and 3 games (Spider-Man, FC24). Barely used, immaculate condition.",
            price = 7800.00,
            category = "Electronics",
            location = "Durban Central",
            sellerId = trustedId,
            sellerName = "Sarah's Furnitures",
            sellerRating = 4.9f,
            sellerVerification = "TRUSTED",
            isFeatured = false,
            aiScamChecked = true,
            aiScamScore = 5,
            aiScamStatus = "SAFE",
            aiScamAnalysis = "Normal resale pricing profile match. Trusted seller score confirmed."
        ))

        // 3. Messages seeds
        val chatPartnerIds = listOf(trustedId, verifiedId, scamUserId)
        for (recipientId in chatPartnerIds) {
            val ids = listOf(adminId, recipientId).sorted()
            val chatId = "${ids[0]}_${ids[1]}"
            val partner = repository.getUserById(recipientId) ?: continue
            repository.insertMessage(MessageEntity(
                chatId = chatId,
                senderId = recipientId,
                senderName = partner.name,
                messageText = "Hi Thabo, thank you for verifying my listing on BUY SAFE. Appreciate the high security here!",
                timestamp = System.currentTimeMillis() - 100000
            ))
            repository.insertMessage(MessageEntity(
                chatId = chatId,
                senderId = adminId,
                senderName = "Thabo Admin",
                messageText = "Pleasure! We want to keep BUY SAFE the safest online marketplace in SA.",
                timestamp = System.currentTimeMillis() - 50000
            ))
        }

        // Add a suspicious message seed from scamUser
        val userTest = repository.getUserByEmail("admin@buysafe.co.za") ?: return
        val testIds = listOf(userTest.id, scamUserId).sorted()
        val testChatId = "${testIds[0]}_${testIds[1]}"
        repository.insertMessage(MessageEntity(
            chatId = testChatId,
            senderId = scamUserId,
            senderName = "QuickDeals99",
            messageText = "Transfer R1500 to my Capitec card now to reserve it before someone else does! Fast fast!",
            timestamp = System.currentTimeMillis() - 20000,
            scamFlagged = true,
            scamWarning = "Safety Alert: Seller requested quick bank deposit to lock in a deal."
        ))
    }
}
