package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BuySafeRepository(private val database: BuySafeDatabase) {

    private val userDao = database.userDao()
    private val listingDao = database.listingDao()
    private val messageDao = database.messageDao()
    private val transactionDao = database.transactionDao()

    // --- Users ---
    val allUsers: Flow<List<UserEntity>> = userDao.getAllUsersFlow()

    suspend fun getUserByEmail(email: String): UserEntity? = withContext(Dispatchers.IO) {
        userDao.getUserByEmail(email)
    }

    suspend fun getUserById(id: Int): UserEntity? = withContext(Dispatchers.IO) {
        userDao.getUserById(id)
    }

    suspend fun insertUser(user: UserEntity): Long = withContext(Dispatchers.IO) {
        userDao.insertUser(user)
    }

    suspend fun updateUser(user: UserEntity) = withContext(Dispatchers.IO) {
        userDao.updateUser(user)
    }

    // --- Listings ---
    val allListings: Flow<List<ListingEntity>> = listingDao.getAllListingsFlow()

    fun getListingsByCategory(category: String): Flow<List<ListingEntity>> = 
        listingDao.getListingsByCategory(category)

    fun getListingsBySeller(sellerId: Int): Flow<List<ListingEntity>> = 
        listingDao.getListingsBySeller(sellerId)

    suspend fun getListingById(id: Int): ListingEntity? = withContext(Dispatchers.IO) {
        listingDao.getListingById(id)
    }

    suspend fun insertListing(listing: ListingEntity): Long = withContext(Dispatchers.IO) {
        listingDao.insertListing(listing)
    }

    suspend fun updateListing(listing: ListingEntity) = withContext(Dispatchers.IO) {
        listingDao.updateListing(listing)
    }

    suspend fun deleteListing(id: Int) = withContext(Dispatchers.IO) {
        listingDao.deleteListingById(id)
    }

    // --- Messages ---
    val allMessages: Flow<List<MessageEntity>> = messageDao.getAllMessagesFlow()
    val activeChatIds: Flow<List<String>> = messageDao.getAllActiveChatIdsFlow()

    fun getMessagesForChat(chatId: String): Flow<List<MessageEntity>> = 
        messageDao.getMessagesForChatFlow(chatId)

    suspend fun insertMessage(message: MessageEntity): Long = withContext(Dispatchers.IO) {
        messageDao.insertMessage(message)
    }

    suspend fun updateMessageScamStatus(id: Int, flagged: Boolean, warning: String) = withContext(Dispatchers.IO) {
        messageDao.updateMessageScamStatus(id, flagged, warning)
    }

    // --- Transactions ---
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactionsFlow()

    fun getTransactionsForUser(userId: Int): Flow<List<TransactionEntity>> = 
        transactionDao.getTransactionsForUserFlow(userId)

    suspend fun getTransactionById(id: Int): TransactionEntity? = withContext(Dispatchers.IO) {
        transactionDao.getTransactionById(id)
    }

    suspend fun insertTransaction(transaction: TransactionEntity): Long = withContext(Dispatchers.IO) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun updateTransaction(transaction: TransactionEntity) = withContext(Dispatchers.IO) {
        transactionDao.updateTransaction(transaction)
    }
}
