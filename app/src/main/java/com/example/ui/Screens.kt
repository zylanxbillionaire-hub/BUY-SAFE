package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.*
import com.example.viewmodel.BuySafeViewModel
import java.text.NumberFormat
import java.util.*

// Formatter for South African Rands
fun formatRand(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale("en", "ZA"))
    return format.format(amount)
}

// Global visual style constants
private val RoundedLg = RoundedCornerShape(16.dp)
private val RoundedMd = RoundedCornerShape(12.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppNavigation(
    viewModel: BuySafeViewModel,
    modifier: Modifier = Modifier
) {
    val userState by viewModel.currentUser.collectAsState()
    var currentTab by remember { mutableStateOf("market") }
    val detailListing by viewModel.selectedListing.collectAsState()
    val chatPartner by viewModel.activeChatPartner.collectAsState()

    // Screen switching layout
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        if (userState == null) {
            // Authentication Layer
            AuthScreen(viewModel = viewModel)
        } else {
            val user = userState!!
            
            // Nested Screen layers (highest hierarchy overrides)
            when {
                detailListing != null -> {
                    ProductDetailScreen(
                        listing = detailListing!!,
                        viewModel = viewModel,
                        onBack = { viewModel.selectListingForDetail(null) },
                        onStartChat = { partner ->
                            viewModel.enterChatWith(partner)
                            viewModel.selectListingForDetail(null)
                            currentTab = "chats"
                        }
                    )
                }
                chatPartner != null -> {
                    SecureChatScreen(
                        partner = chatPartner!!,
                        viewModel = viewModel,
                        onBack = { viewModel.enterChatWith(null) }
                    )
                }
                else -> {
                    // Standard Home Tabs
                    Scaffold(
                        bottomBar = {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 8.dp
                            ) {
                                NavigationBarItem(
                                    selected = currentTab == "market",
                                    onClick = { currentTab = "market" },
                                    icon = { Icon(Icons.Default.Storefront, contentDescription = "Market") },
                                    label = { Text("Market") },
                                    modifier = Modifier.testTag("nav_market_tab")
                                )
                                NavigationBarItem(
                                    selected = currentTab == "chats",
                                    onClick = { currentTab = "chats" },
                                    icon = { Icon(Icons.Default.Forum, contentDescription = "Chats") },
                                    label = { Text("Chats") },
                                    modifier = Modifier.testTag("nav_chats_tab")
                                )
                                NavigationBarItem(
                                    selected = currentTab == "upload",
                                    onClick = { currentTab = "upload" },
                                    icon = { Icon(Icons.Default.AddCircleOutline, contentDescription = "Sell") },
                                    label = { Text("Sell") },
                                    modifier = Modifier.testTag("nav_upload_tab")
                                )
                                NavigationBarItem(
                                    selected = currentTab == "profile",
                                    onClick = { currentTab = "profile" },
                                    icon = { Icon(Icons.Default.AccountCircle, contentDescription = "Profile") },
                                    label = { Text("Profile") },
                                    modifier = Modifier.testTag("nav_profile_tab")
                                )
                                if (user.role == "ADMIN") {
                                    NavigationBarItem(
                                        selected = currentTab == "admin",
                                        onClick = { currentTab = "admin" },
                                        icon = { Icon(Icons.Default.Security, contentDescription = "Admin") },
                                        label = { Text("Admin") },
                                        modifier = Modifier.testTag("nav_admin_tab")
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            when (currentTab) {
                                "market" -> MarketHomeScreen(viewModel = viewModel)
                                "chats" -> ActiveChatsListScreen(viewModel = viewModel)
                                "upload" -> UploadItemScreen(viewModel = viewModel, onComplete = { currentTab = "market" })
                                "profile" -> ProfileScreen(viewModel = viewModel)
                                "admin" -> if (user.role == "ADMIN") AdminDashboardScreen(viewModel = viewModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 1: SPLASH & AUTHENTICATION SCREEN ---
@Composable
fun AuthScreen(viewModel: BuySafeViewModel) {
    val authError by viewModel.authError.collectAsState()
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var isRegisterState by remember { mutableStateOf(false) }

    val gradient = Brush.verticalGradient(
        colors = listOf(TrustBlue, Color(0xFF072A4E))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradient)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Visual App Branding Header
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedLg)
                    .background(Color.White.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = "Buy Safe Shield Logo",
                    tint = Color.White,
                    modifier = Modifier.size(52.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "BUY SAFE",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 2.sp
                )
            )
            
            Text(
                text = "Buy and sell with confidence.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = Color.White.copy(alpha = 0.8f),
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
            )
            
            Spacer(modifier = Modifier.height(36.dp))

            // Auth Panel Card
            Card(
                shape = RoundedLg,
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedLg)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isRegisterState) "Create Account" else "Welcome Back",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = TrustBlue
                        )
                    )
                    
                    Text(
                        text = if (isRegisterState) 
                            "Get verified to start trading safely in SA." 
                        else 
                            "Sign in securely with email username",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                    )

                    authError?.let { error ->
                        Text(
                            text = error,
                            color = RiskRed,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RiskRed.copy(alpha = 0.08f), RoundedMd)
                                .padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Email field
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        placeholder = { Text("you@example.co.za") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input"),
                        shape = RoundedMd
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Optional nickname field for Registration
                    if (isRegisterState) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Nickname / Business Name") },
                            placeholder = { Text("Sarah's Furnitures") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_username_input"),
                            shape = RoundedMd
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Log In or Register CTA
                    Button(
                        onClick = {
                            if (email.isNotBlank()) {
                                viewModel.login(email.trim(), username.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TrustBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auth_action_button"),
                        shape = RoundedMd
                    ) {
                        Text(if (isRegisterState) "Sign Up Safely" else "Log In")
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    TextButton(
                        onClick = {
                            isRegisterState = !isRegisterState
                            viewModel.login("", "") // Clear past error state
                        }
                    ) {
                        Text(
                            text = if (isRegisterState) 
                                "Already have an account? Log In" 
                            else 
                                "New to BUY SAFE? Create safe account",
                            color = AccentBlue,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            // South African Escrow Trust Pledge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Shield Guard",
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "South Africa's safest online marketplace.",
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

// --- SCREEN 2: MARKET PLACE HOME SCREEN ---
@Composable
fun MarketHomeScreen(viewModel: BuySafeViewModel) {
    val listings by viewModel.filteredListings.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()

    val categories = listOf("All", "Electronics", "Vehicles", "Furniture", "Other")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Safe Trust Banner Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(TrustBlue)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = "Shield Logo",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "BUY SAFE Escrow Secured",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "3% Flat Fee",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Search Bar Block
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.searchQuery.value = it },
            placeholder = { Text("Search South African deals, suburbs, titles...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear text")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("market_search_input"),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedMd
        )

        // Categories Tabs Scrollable Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            categories.forEach { category ->
                val isSelected = selectedCategory == category
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isSelected) TrustBlue else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) TrustBlue else Color.LightGray.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clickable { viewModel.selectedCategory.value = category }
                        .testTag("category_pill_$category")
                ) {
                    Text(
                        text = category,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Grid Listings Display
        if (listings.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.SentimentDissatisfied,
                        contentDescription = "Empty Marketplace Icon",
                        tint = Color.Gray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No Listings Match Scopes",
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                    Text(
                        text = "Try refining search words or selecting other categories.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listings) { item ->
                    MarketListingCard(
                        listing = item,
                        onClick = { viewModel.selectListingForDetail(item) }
                    )
                }
            }
        }
    }
}

// Listing Item Grid Card Component
@Composable
fun MarketListingCard(listing: ListingEntity, onClick: () -> Unit) {
    Card(
        shape = RoundedMd,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("listing_card_${listing.id}")
            .shadow(1.dp, RoundedMd)
    ) {
        Column {
            // Simulated Visual Image Frame (custom backgrounds, representing categories)
            val bgGradient = when (listing.category) {
                "Vehicles" -> Brush.verticalGradient(listOf(Color(0xFF8E9EAB), Color(0xFFEEF2F3)))
                "Electronics" -> Brush.verticalGradient(listOf(Color(0xFF3A6073), Color(0xFF3A7BD5)))
                "Furniture" -> Brush.verticalGradient(listOf(Color(0xFFD3A25D), Color(0xFFECEEF2)))
                else -> Brush.verticalGradient(listOf(TrustBlue.copy(alpha = 0.5f), IceBlueBg))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp)
                    .background(bgGradient)
                    .padding(8.dp)
            ) {
                // Category Mock Illustration Icon
                Icon(
                    imageVector = when (listing.category) {
                        "Vehicles" -> Icons.Default.DirectionsCar
                        "Electronics" -> Icons.Default.Smartphone
                        "Furniture" -> Icons.Default.Weekend
                        else -> Icons.Default.Category
                    },
                    contentDescription = "Product Category Mock Shape",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier
                        .size(44.dp)
                        .align(Alignment.Center)
                )

                // Feature Listing Boost Accent Tag
                if (listing.isFeatured) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFFFD54F),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Star, "Featured badge", tint = Color(0xFFE65100), modifier = Modifier.size(10.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("BOOSTED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                        }
                    }
                }

                // AI Safety Status Frame
                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Safe shield badge
                    val shieldColor = when (listing.aiScamStatus) {
                        "SAFE" -> SafeGreen
                        "SUSPICIOUS" -> Color(0xFFF57C00)
                        "HIGH_RISK" -> RiskRed
                        else -> Color.Gray
                    }
                    val statusText = when (listing.aiScamStatus) {
                        "SAFE" -> "AI Safe"
                        "SUSPICIOUS" -> "AI Audit"
                        "HIGH_RISK" -> "AI SCAM"
                        else -> "Pending ID"
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = shieldColor,
                        modifier = Modifier.shadow(2.dp, RoundedCornerShape(6.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (listing.aiScamStatus == "SAFE") Icons.Default.Shield else Icons.Default.ReportProblem,
                                contentDescription = "Safety icon badge",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(statusText, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                    }
                }
            }

            // Text/Details Column content
            Column(
                modifier = Modifier.padding(10.dp)
            ) {
                Text(
                    text = listing.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Text(
                    text = formatRand(listing.price),
                    fontWeight = FontWeight.ExtraBold,
                    color = TrustBlue,
                    fontSize = 15.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Location Suburb label
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = "Location Pin",
                        tint = Color.Gray,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = listing.location,
                        fontSize = 10.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Seller Trust Tier Badge Indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val verifyIcon = when (listing.sellerVerification) {
                        "TRUSTED" -> Icons.Default.MilitaryTech
                        "VERIFIED" -> Icons.Default.CheckCircle
                        else -> Icons.Default.AccountCircle
                    }
                    val verifyColor = when (listing.sellerVerification) {
                        "TRUSTED" -> Color(0xFFE65100)
                        "VERIFIED" -> SafeGreen
                        else -> Color.Gray
                    }
                    Icon(
                        imageVector = verifyIcon,
                        contentDescription = "Verification Badge",
                        tint = verifyColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = listing.sellerName,
                        fontSize = 10.sp,
                        color = Color.DarkGray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

// --- SCREEN 3: PRODUCT DETAIL SCREEN (Safety Focus) ---
@Composable
fun ProductDetailScreen(
    listing: ListingEntity,
    viewModel: BuySafeViewModel,
    onBack: () -> Unit,
    onStartChat: (UserEntity) -> Unit
) {
    val users by viewModel.allUsers.collectAsState()
    val seller = users.find { it.id == listing.sellerId }
    var showBuyDialog by remember { mutableStateOf(false) }
    var reportSubmitted by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = { Text("Secure Product Detail", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
        ) {
            // Big Banner Header image mock
            val bgGradient = when (listing.category) {
                "Vehicles" -> Brush.verticalGradient(listOf(Color(0xFF8E9EAB), Color(0xFFEEF2F3)))
                "Electronics" -> Brush.verticalGradient(listOf(Color(0xFF3A6073), Color(0xFF3A7BD5)))
                "Furniture" -> Brush.verticalGradient(listOf(Color(0xFFD3A25D), Color(0xFFECEEF2)))
                else -> Brush.verticalGradient(listOf(TrustBlue.copy(alpha = 0.5f), IceBlueBg))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(bgGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (listing.category) {
                        "Vehicles" -> Icons.Default.DirectionsCar
                        "Electronics" -> Icons.Default.Smartphone
                        "Furniture" -> Icons.Default.Weekend
                        else -> Icons.Default.Category
                    },
                    contentDescription = "Category item icon",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(80.dp)
                )
            }

            // Description and Price Column content
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = listing.category.uppercase(),
                        color = AccentBlue,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = listing.location,
                        color = Color.Gray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = listing.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = formatRand(listing.price),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = TrustBlue
                )

                Spacer(modifier = Modifier.height(16.dp))

                // CRITICAL SAFETY SHIELD: GEMINI AI SCAM REPORT
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedMd,
                    colors = CardDefaults.cardColors(
                        containerColor = when (listing.aiScamStatus) {
                            "SAFE" -> SafeGreen.copy(alpha = 0.05f)
                            "SUSPICIOUS" -> Color(0xFFFFF9C4).copy(alpha = 0.2f)
                            "HIGH_RISK" -> RiskRed.copy(alpha = 0.05f)
                            else -> Color.Gray.copy(alpha = 0.05f)
                        }
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = when (listing.aiScamStatus) {
                            "SAFE" -> SafeGreen.copy(alpha = 0.3f)
                            "SUSPICIOUS" -> Color(0xFFFFB300)
                            "HIGH_RISK" -> RiskRed
                            else -> Color.LightGray
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = when (listing.aiScamStatus) {
                                    "SAFE" -> Icons.Default.Shield
                                    "SUSPICIOUS" -> Icons.Default.ReportProblem
                                    "HIGH_RISK" -> Icons.Default.Gavel
                                    else -> Icons.Default.HourglassEmpty
                                },
                                contentDescription = "Scam shield indicator icon",
                                tint = when (listing.aiScamStatus) {
                                    "SAFE" -> SafeGreen
                                    "SUSPICIOUS" -> Color(0xFFF57C00)
                                    "HIGH_RISK" -> RiskRed
                                    else -> Color.Gray
                                },
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "BUY SAFE AI Security Report",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when (listing.aiScamStatus) {
                                    "SAFE" -> SafeGreen
                                    "SUSPICIOUS" -> Color(0xFFF57C00)
                                    "HIGH_RISK" -> RiskRed
                                    else -> Color.Gray
                                }
                            ) {
                                Text(
                                    text = "Risk: ${listing.aiScamScore}%",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = listing.aiScamAnalysis,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        // If admin or test scanner, allow quick re-scans via Gemini!
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = { viewModel.adminScanListingAI(listing) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Icon(Icons.Default.Refresh, "Refresh Scan", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Re-Scan with Gemini AI", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AccentBlue)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Product Description text card
                Text(
                    text = "Product Description",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedMd,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Text(
                        text = listing.description,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                        color = Color.DarkGray
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // SELLER PROFILE CARD
                Text(
                    text = "Seller Information",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedLg,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Custom avatar
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(TrustBlue, AccentBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = listing.sellerName.take(2).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = listing.sellerName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                
                                // Seller Verification badge custom styled
                                val statusLabel = listing.sellerVerification
                                val colorLabel = when (statusLabel) {
                                    "TRUSTED" -> Color(0xFFE65100)
                                    "VERIFIED" -> SafeGreen
                                    else -> Color.Gray
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = colorLabel.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, colorLabel.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = statusLabel,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colorLabel,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            // Ratings star block elements
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, "Rating Star", tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = String.format(Locale.ROOT, "%.1f", listing.sellerRating),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "(${if (listing.sellerVerification == "TRUSTED") "12" else "3"} successful deals)",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ESCROW PAYMENTS EXPLAINER CARD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedMd,
                    colors = CardDefaults.cardColors(containerColor = TrustBlue.copy(alpha = 0.05f)),
                    border = BorderStroke(1.dp, TrustBlue.copy(alpha = 0.15f))
                ) {
                    Row(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Default.Shield, "Shield Guard", tint = TrustBlue, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("How Escrow Secures You", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TrustBlue)
                            Text(
                                "When you click Buy Safely, the money is secured in BUY SAFE's vaults. It is only released to the seller once you receive the item. No upfront scams.",
                                fontSize = 11.sp,
                                color = TextDark.copy(alpha = 0.8f),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // DIRECT SECURE ACTION BUTTONS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Chat option
                    OutlinedButton(
                        onClick = {
                            if (seller != null) {
                                onStartChat(seller)
                            } else {
                                // Dynamic fallback seller
                                onStartChat(UserEntity(
                                    id = listing.sellerId,
                                    name = listing.sellerName,
                                    email = "seller@buysafe.co.za",
                                    password = "password",
                                    verificationStatus = listing.sellerVerification,
                                    rating = listing.sellerRating
                                ))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_chat_button"),
                        shape = RoundedMd,
                        border = BorderStroke(1.dp, TrustBlue)
                    ) {
                        Icon(Icons.Default.Forum, "Chat", tint = TrustBlue)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Secure Chat", color = TrustBlue)
                    }

                    // Buy Safely Escrow CTA
                    Button(
                        onClick = { showBuyDialog = true },
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("detail_buy_safely_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = TrustBlue),
                        shape = RoundedMd
                    ) {
                        Icon(Icons.Default.Verified, "Verify", tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buy Safely (Escrow)", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // REPORT SCAM LINK
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (reportSubmitted) {
                        Text(
                            text = "Report has been safely received by JHB Admin.",
                            color = SafeGreen,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { reportSubmitted = true }
                                .padding(8.dp)
                        ) {
                            Icon(Icons.Default.Flag, "Flag report scam", tint = RiskRed, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Report scam or fake listing", color = RiskRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Purchase dialog framework
    if (showBuyDialog) {
        AlertDialog(
            onDismissRequest = { showBuyDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, "Buy Safe Trust", tint = TrustBlue, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Secure Escrow Checkout", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "You are initiating an escrow purchase of:",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = listing.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(IceBlueBg, RoundedMd)
                            .padding(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Item Price:", fontSize = 12.sp)
                            Text(formatRand(listing.price), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Secured Vault Fee:", fontSize = 12.sp)
                            Text("R0.00 (Paid by Seller)", color = SafeGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Total Escrow Deposit:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(formatRand(listing.price), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = TrustBlue)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "✓ Money will remain in Buy Safe vaults. It is only released once the item is with you. 100% scam proof.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SafeGreen,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.initiateEscrowPurchase(listing) {
                            showBuyDialog = false
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TrustBlue)
                ) {
                    Text("Deposit & Buy Safely")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBuyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

// --- SCREEN 4: UPLOAD ITEM SCREEN ---
@Composable
fun UploadItemScreen(viewModel: BuySafeViewModel, onComplete: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Electronics") }
    var isFeatured by remember { mutableStateOf(false) }
    var termsChecked by remember { mutableStateOf(false) }
    
    val categories = listOf("Electronics", "Vehicles", "Furniture", "Other")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "Upload List Safely",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = TrustBlue
        )
        Text(
            text = "Every item is checked by BUY SAFE AI scan before release.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Title text input
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Product Title") },
            placeholder = { Text("e.g. PlayStation 5 Pro (Unopened)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_title_input"),
            shape = RoundedMd
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Category Selection
        Text("Category", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            categories.forEach { cat ->
                val isSel = category == cat
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSel) TrustBlue else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (isSel) TrustBlue else Color.LightGray),
                    modifier = Modifier
                        .padding(end = 8.dp, bottom = 4.dp)
                        .clickable { category = cat }
                ) {
                    Text(
                        text = cat,
                        color = if (isSel) Color.White else MaterialTheme.colorScheme.onBackground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Price in Rands input
        OutlinedTextField(
            value = priceStr,
            onValueChange = { priceStr = it },
            label = { Text("Price (South African Rand - ZAR)") },
            placeholder = { Text("e.g. 7500") },
            singleLine = true,
            leadingIcon = { Text("R ", fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(start = 12.dp)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_price_input"),
            shape = RoundedMd
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Suburb/Suburb location input
        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text("Suburb & Province") },
            placeholder = { Text("e.g. Melville, JHB") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Place, "Location map pin", tint = Color.Gray) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_location_input"),
            shape = RoundedMd
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Detailed description field
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Detailed Description") },
            placeholder = { Text("Describe the items condition, what is included, etc.") },
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .testTag("upload_description_input"),
            shape = RoundedMd
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Feature Listing switch
        Card(
            shape = RoundedMd,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Insights, "Boost Icon", tint = Color(0xFFF57C00), modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Featured Listing Boost", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Pay R20.00 to boost visibility score.", fontSize = 10.sp, color = Color.Gray)
                }
                Switch(
                    checked = isFeatured,
                    onCheckedChange = { isFeatured = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = TrustBlue)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Escrow fee terms agreements
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = termsChecked,
                onCheckedChange = { termsChecked = it },
                colors = CheckboxDefaults.colors(checkedColor = TrustBlue)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "I agree to escrow terms. If item sells, BUY SAFE holds payment, secures 3% (R" + 
                       String.format(Locale.ROOT, "%.2f", (priceStr.toDoubleOrNull() ?: 0.0) * 0.03) + 
                       " commission) and pays me R" + 
                       String.format(Locale.ROOT, "%.2f", (priceStr.toDoubleOrNull() ?: 0.0) * 0.97) + 
                       " safely upon client delivery.",
                fontSize = 10.sp,
                lineHeight = 13.sp,
                color = Color.DarkGray
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Action CTA
        val isFormValid = title.isNotBlank() && description.isNotBlank() && 
                          (priceStr.toDoubleOrNull() != null) && location.isNotBlank() && termsChecked

        Button(
            onClick = {
                val prNum = priceStr.toDoubleOrNull() ?: 0.0
                viewModel.uploadListing(
                    title = title,
                    description = description,
                    price = prNum,
                    category = category,
                    location = location,
                    imageUri = "",
                    onComplete = onComplete
                )
            },
            enabled = isFormValid,
            colors = ButtonDefaults.buttonColors(containerColor = TrustBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("upload_submit_button"),
            shape = RoundedMd
        ) {
            Text("Publish Safely (Triggers AI Scan)", fontWeight = FontWeight.Bold)
        }
    }
}

// --- SCREEN 5: INBOX CHATS LIST SCREEN ---
@Composable
fun ActiveChatsListScreen(viewModel: BuySafeViewModel) {
    val messages by viewModel.allMessages.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val users by viewModel.allUsers.collectAsState()

    // Deduplicate chats based on unique sender/recipients matching currentUser
    val activeChatRooms = remember(messages, currentUser) {
        if (currentUser == null) emptyList() else {
            val myId = currentUser!!.id
            val chatIds = messages.filter { msg ->
                val parts = msg.chatId.split("_")
                parts.size == 2 && (parts[0].toIntOrNull() == myId || parts[1].toIntOrNull() == myId)
            }.map { it.chatId }.distinct()

            chatIds.mapNotNull { chatId ->
                val pIds = chatId.split("_")
                val otherId = pIds.first { it.toInt() != myId }.toInt()
                val partner = users.find { it.id == otherId }
                val lastMsg = messages.filter { it.chatId == chatId }.maxByOrNull { it.timestamp }
                if (partner != null && lastMsg != null) {
                    Pair(partner, lastMsg)
                } else null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(TrustBlue)
                .padding(16.dp)
        ) {
            Text(
                "Secure Messaging Hub",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        if (activeChatRooms.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ChatBubbleOutline, "Empty inbox icon", tint = Color.LightGray, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No Active Secure Channels", fontWeight = FontWeight.Bold, color = Color.Gray)
                    Text("Tap 'Secure Chat' on any listing to negotiate safely.", fontSize = 11.sp, color = Color.Gray)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(activeChatRooms) { (partner, lastMessage) ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.enterChatWith(partner) }
                            .testTag("chat_row_${partner.id}"),
                        shape = RoundedMd,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Avatar block
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(TrustBlue, AccentBlue))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(partner.name.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.ExtraBold)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(partner.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        
                                        // Secure tier indicator badge
                                        val cLabel = when (partner.verificationStatus) {
                                            "TRUSTED" -> Color(0xFFE65100)
                                            "VERIFIED" -> SafeGreen
                                            else -> Color.Gray
                                        }
                                        Icon(
                                            imageVector = if (partner.verificationStatus == "TRUSTED") Icons.Default.MilitaryTech else Icons.Default.CheckCircle,
                                            contentDescription = "Badge",
                                            tint = cLabel,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = lastMessage.messageText,
                                    fontSize = 12.sp,
                                    color = if (lastMessage.scamFlagged) RiskRed else Color.Gray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = if (lastMessage.scamFlagged) FontWeight.ExtraBold else FontWeight.Normal
                                )
                            }
                            
                            if (lastMessage.scamFlagged) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Scam Warn",
                                    tint = RiskRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SCREEN 6: SECURE CHAT ROOM SCREEN (AI Warnings) ---
@Composable
fun SecureChatScreen(partner: UserEntity, viewModel: BuySafeViewModel, onBack: () -> Unit) {
    val messages by viewModel.activeChatMessages.collectAsState()
    var smsText by remember { mutableStateOf("") }
    var mockVoiceSent by remember { mutableStateOf(false) }

    // Identify if any active messages are flagged for scams
    val activeScamTrigger = messages.any { it.scamFlagged }

    Scaffold(
        topBar = {
            @OptIn(ExperimentalMaterial3Api::class)
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(TrustBlue, AccentBlue))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(partner.name.take(2).uppercase(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(partner.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Rating Hub: " + String.format(Locale.ROOT, "%.1f", partner.rating) + " ★ | " + partner.verificationStatus,
                                fontSize = 10.sp,
                                color = Color.Gray
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // DANGER WARNING HEADER FOR SUSPICIOUS CHAT ANOMALIES
            AnimatedVisibility(visible = activeScamTrigger, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = RiskRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, RiskRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ReportProblem, "Scam Danger Logo", tint = RiskRed, modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("BUY SAFE AI Scam Warning!", color = RiskRed, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            Text(
                                "Our security shield detected suspicious payment or money transfer terms. Never pay via direct deposit; use Buy Safe Escrow.",
                                fontSize = 10.sp,
                                color = TextDark,
                                lineHeight = 12.sp
                            )
                        }
                    }
                }
            }

            // Normal Escrow Reminder Tag
            if (!activeScamTrigger) {
                Surface(
                    color = SafeGreen.copy(alpha = 0.05f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Verified, "Verified tick", tint = SafeGreen, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chat secured: Money is held inside Escrow automatically.", color = SafeGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Message list items scrolling Column
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    val isMe = msg.senderId != partner.id
                    ChatBubble(message = msg, isMe = isMe)
                }
            }

            // Safety quick action buttons row inside chat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mimic voice notes link
                IconButton(onClick = {
                    viewModel.sendChatMessage("🎙 Shared voice note note [12s]", "VOICE")
                    mockVoiceSent = true
                }) {
                    Icon(Icons.Default.Mic, "Voice note note mimic", tint = if (mockVoiceSent) SafeGreen else Color.Gray)
                }

                // Block/Report option details
                TextButton(
                    onClick = {
                        viewModel.sendChatMessage("⚠️ Reported user for off-platform payment attempts.", "TEXT")
                        viewModel.adminBanUser(partner.id) // Protect by banning user in sandbox!
                    }
                ) {
                    Icon(Icons.Default.Gavel, "Banter scammer icon", tint = RiskRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Report Scam / Ban", color = RiskRed, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            // Chat typing row container
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = smsText,
                    onValueChange = { smsText = it },
                    placeholder = { Text("Type securely...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_text")
                        .padding(end = 6.dp),
                    maxLines = 2,
                    shape = RoundedMd
                )

                IconButton(
                    onClick = {
                        if (smsText.isNotBlank()) {
                            viewModel.sendChatMessage(smsText.trim())
                            smsText = ""
                        }
                    },
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send Chat",
                        tint = TrustBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

// Custom Message Chat Bubble Composable
@Composable
fun ChatBubble(message: MessageEntity, isMe: Boolean) {
    val cornerRadius = 14.dp
    val bubbleShape = if (isMe) {
        RoundedCornerShape(
            topStart = cornerRadius,
            topEnd = cornerRadius,
            bottomStart = cornerRadius,
            bottomEnd = 0.dp
        )
    } else {
        RoundedCornerShape(
            topStart = cornerRadius,
            topEnd = cornerRadius,
            bottomStart = 0.dp,
            bottomEnd = cornerRadius
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier.widthIn(max = 280.dp),
            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
        ) {
            Surface(
                shape = bubbleShape,
                color = if (isMe) TrustBlue else MaterialTheme.colorScheme.surface,
                border = if (!isMe) BorderStroke(1.dp, BorderLight) else null,
                shadowElevation = 1.dp
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = message.messageText,
                        color = if (isMe) Color.White else TextDark,
                        fontSize = 13.sp
                    )

                    // Display image indicator or voice details if any
                    if (message.mediaType == "VOICE") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(Icons.Default.VolumeUp, "Audio voice note", tint = if (isMe) Color.White else TrustBlue, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Voice clip playing", fontSize = 10.sp, color = if (isMe) Color.White.copy(alpha = 0.8f) else Color.Gray)
                        }
                    }
                }
            }

            // DANGER MESSAGE FLAGGED EXPLANATION ACCENT
            if (message.scamFlagged && message.scamWarning.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = RiskRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, RiskRed),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = message.scamWarning,
                        color = RiskRed,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// --- SCREEN 7: USER SECURED PROFILE SCREEN ---
@Composable
fun ProfileScreen(viewModel: BuySafeViewModel) {
    val userState by viewModel.currentUser.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()

    val user = userState ?: return

    // Calculate user escrow metrics
    val myTransactions = transactions.filter { it.buyerId == user.id || it.sellerId == user.id }
    val escrowHoldsCount = myTransactions.count { it.escrowStatus == "SECURED" }
    val completedCount = myTransactions.count { it.escrowStatus == "RELEASED" }

    var inputDocName by remember { mutableStateOf("") }
    var inputSelfieUri by remember { mutableStateOf("") }
    var verSubmittedMessage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Upper Profile branding header
        Card(
            shape = RoundedLg,
            colors = CardDefaults.cardColors(containerColor = TrustBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(user.name.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(user.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        // Verification tier level indicator
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = user.verificationStatus,
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(user.email, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    Text("Role Privilege: " + user.role, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ESCROW TRANSACTION HISTORY RECORDS
        Text(
            text = "My Escrow Dealings",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            shape = RoundedMd,
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, BorderLight),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("SAFE HOLDS", fontSize = 10.sp, color = Color.Gray)
                        Text(escrowHoldsCount.toString(), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = AccentBlue)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("COMPLETED DEALS", fontSize = 10.sp, color = Color.Gray)
                        Text(completedCount.toString(), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = SafeGreen)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("TRUST SCORE", fontSize = 10.sp, color = Color.Gray)
                        Text(String.format(Locale.ROOT, "%.1f ★", user.rating), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFFFFB300))
                    }
                }

                if (myTransactions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Transactions Log:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    myTransactions.take(3).forEach { tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(tx.listingTitle, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val actionText = if (tx.buyerId == user.id) "Bought from ${tx.sellerName}" else "Sold to ${tx.buyerName}"
                                Text(actionText, fontSize = 10.sp, color = Color.Gray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatRand(tx.amount), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TrustBlue)
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = when (tx.escrowStatus) {
                                        "SECURED" -> AccentBlue.copy(alpha = 0.12f)
                                        "RELEASED" -> SafeGreen.copy(alpha = 0.12f)
                                        else -> RiskRed.copy(alpha = 0.12f)
                                    }
                                ) {
                                    Text(
                                        text = tx.escrowStatus,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (tx.escrowStatus) {
                                            "SECURED" -> AccentBlue
                                            "RELEASED" -> SafeGreen
                                            else -> RiskRed
                                        },
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // UPLOAD SELLER ID FOR VERIFICATION (PHASE 2 ROADMAP ADVANCEMENT)
        if (user.verificationStatus == "BASIC" && !user.verificationSubmitted) {
            Text(
                text = "Apply for Verified Seller Badge",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Verified sellers obtain 2x more visibility. Enter ID selfie details to apply for Melville moderate panel checks.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Card(
                shape = RoundedMd,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    OutlinedTextField(
                        value = inputDocName,
                        onValueChange = { inputDocName = it },
                        label = { Text("National ID Number or Card Doc Name") },
                        placeholder = { Text("e.g. South African Identity Card 9801...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedMd
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = inputSelfieUri,
                        onValueChange = { inputSelfieUri = it },
                        label = { Text("Selfie Image URI (Simulated upload)") },
                        placeholder = { Text("e.g. URI: content://media/selfie.jpg") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedMd
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (inputDocName.isNotBlank() && inputSelfieUri.isNotBlank()) {
                                viewModel.submitVerification(inputDocName, inputSelfieUri)
                                verSubmittedMessage = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TrustBlue),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedMd
                    ) {
                        Text("Submit Verification Details")
                    }
                }
            }
        } else if (user.verificationSubmitted) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9C4)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.HourglassEmpty, "Pending Audit", tint = Color(0xFFF57C00))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Verification Audit Pending JHB Admin Check", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFF57C00))
                        Text("We will review document '${user.idDocumentName}' and verify the selfie matching securely.", fontSize = 10.sp, color = Color.DarkGray)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Log out button CTA
        Button(
            onClick = { viewModel.logout() },
            colors = ButtonDefaults.buttonColors(containerColor = RiskRed),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("profile_logout_button"),
            shape = RoundedMd
        ) {
            Icon(Icons.Default.Logout, "Logout icon")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Logout Secure Session", fontWeight = FontWeight.Bold)
        }
    }
}

// --- SCREEN 8: ADMIN SECURITY PANEL ---
@Composable
fun AdminDashboardScreen(viewModel: BuySafeViewModel) {
    val users by viewModel.allUsers.collectAsState()
    val listings by viewModel.allListings.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()

    var activeAdminTab by remember { mutableStateOf("disputes") } // disputes, verifications, bans, listings

    // Calculate admin metrics
    val totalVolume = transactions.sumOf { it.amount }
    val totalRevenueEarned = transactions.sumOf { it.fee }
    val escrowHolds = transactions.filter { it.escrowStatus == "SECURED" }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Admin visual banner header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F172A))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, "Admin logo", tint = Color(0xFF38BDF8), modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "BUY SAFE Admin Security Room",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        // Metrics Summary Scrollable row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0F172A))
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
        ) {
            // Stat 1
            Surface(
                color = Color(0xFF1E293B),
                shape = RoundedMd,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .width(130.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("TOTAL GMV VALUE", fontSize = 8.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Text(formatRand(totalVolume), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
            }
            // Stat 2
            Surface(
                color = Color(0xFF1E293B),
                shape = RoundedMd,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .width(135.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("SAFE COMMISSION REVENUE", fontSize = 8.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Text(formatRand(totalRevenueEarned), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF34D399))
                }
            }
            // Stat 3
            Surface(
                color = Color(0xFF1E293B),
                shape = RoundedMd,
                modifier = Modifier.width(130.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("ACTIVE HELD VAULTS", fontSize = 8.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    Text(formatRand(escrowHolds), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF38BDF8))
                }
            }
        }

        // Sub-tabs switches row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(8.dp)
        ) {
            val tabsLabels = listOf(
                Pair("disputes", "Escrow & Disputes"),
                Pair("verifications", "Seller Verifications"),
                Pair("bans", "Ban Scammers"),
                Pair("listings", "AI Listing Audit")
            )

            tabsLabels.forEach { (route, label) ->
                val isTabActive = activeAdminTab == route
                Button(
                    onClick = { activeAdminTab = route },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTabActive) TrustBlue else MaterialTheme.colorScheme.surface,
                        contentColor = if (isTabActive) Color.White else MaterialTheme.colorScheme.onBackground
                    ),
                    modifier = Modifier.padding(end = 6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = if (!isTabActive) BorderStroke(1.dp, BorderLight) else null
                ) {
                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Divider()

        // Admin Sub Tab content rendering
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(12.dp)
        ) {
            when (activeAdminTab) {
                "disputes" -> AdminDisputesPanel(transactions = transactions, viewModel = viewModel)
                "verifications" -> AdminVerificationsPanel(users = users, viewModel = viewModel)
                "bans" -> AdminBanningPanel(users = users, viewModel = viewModel)
                "listings" -> AdminListingsAuditPanel(listings = listings, viewModel = viewModel)
            }
        }
    }
}

// Admin Disputes layout child
@Composable
fun AdminDisputesPanel(transactions: List<TransactionEntity>, viewModel: BuySafeViewModel) {
    if (transactions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No active escrow items in vault database.", color = Color.Gray, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(transactions) { tx ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedMd,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(tx.listingTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(formatRand(tx.amount), fontWeight = FontWeight.Bold, color = TrustBlue, fontSize = 14.sp)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Buyer: ${tx.buyerName}", fontSize = 11.sp, color = Color.DarkGray)
                            Text("Seller: ${tx.sellerName}", fontSize = 11.sp, color = Color.DarkGray)
                        }

                        // Dispute details
                        if (tx.escrowStatus == "DISPUTED") {
                            Surface(
                                color = RiskRed.copy(alpha = 0.08f),
                                contentColor = RiskRed,
                                shape = RoundedMd,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Text(
                                    "Dispute Reason: ${tx.disputeReason.ifEmpty { "Buyer claimed item did not match description" }}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = when (tx.escrowStatus) {
                                    "SECURED" -> AccentBlue.copy(alpha = 0.12f)
                                    "RELEASED" -> SafeGreen.copy(alpha = 0.12f)
                                    else -> RiskRed.copy(alpha = 0.12f)
                                }
                            ) {
                                Text(
                                    tx.escrowStatus,
                                    color = when (tx.escrowStatus) {
                                        "SECURED" -> AccentBlue
                                        "RELEASED" -> SafeGreen
                                        else -> RiskRed
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            // Resolution control actions
                            if (tx.escrowStatus == "SECURED" || tx.escrowStatus == "DISPUTED") {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    // Refund in case of issues
                                    OutlinedButton(
                                        onClick = { viewModel.refundEscrow(tx) },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.height(32.dp),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("Refund Buyer", fontSize = 10.sp, color = RiskRed)
                                    }

                                    // Release money to seller
                                    Button(
                                        onClick = { viewModel.confirmEscrowRelease(tx) },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.height(32.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text("Force Release", fontSize = 10.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Admin Verifications panel layout child
@Composable
fun AdminVerificationsPanel(users: List<UserEntity>, viewModel: BuySafeViewModel) {
    val pendingVerificationUsers = users.filter { it.verificationSubmitted }

    if (pendingVerificationUsers.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Verification inbox empty. Excellent trade compliance.", color = Color.Gray, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(pendingVerificationUsers) { usr ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedMd,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(usr.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Email: ${usr.email} | Status: ${usr.verificationStatus}", fontSize = 11.sp, color = Color.Gray)

                        Spacer(modifier = Modifier.height(6.dp))
                        
                        Text("Submitted Documents:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("✓ ID Document: ${usr.idDocumentName}", fontSize = 12.sp, color = TrustBlue)
                        Text("✓ Selfie URI: ${usr.selfieImageUri}", fontSize = 12.sp, color = TrustBlue)

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.adminDeclineVerification(usr.id) },
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .height(36.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Reject document", fontSize = 11.sp, color = RiskRed)
                            }

                            Button(
                                onClick = { viewModel.adminApproveVerification(usr.id) },
                                modifier = Modifier.height(36.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SafeGreen),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Approve Verified Badge", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Admin Banning control panel child layout
@Composable
fun AdminBanningPanel(users: List<UserEntity>, viewModel: BuySafeViewModel) {
    val nonAdminUsers = users.filter { it.role != "ADMIN" }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(nonAdminUsers) { usr ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedMd,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(usr.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (usr.isBanned) RiskRed.copy(alpha = 0.12f) else SafeGreen.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = if (usr.isBanned) "BANNED" else "ACTIVE",
                                    color = if (usr.isBanned) RiskRed else SafeGreen,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(usr.email, fontSize = 11.sp, color = Color.Gray)
                        Text("Verification Tier: " + usr.verificationStatus + " | Rating: " + String.format(Locale.ROOT, "%.1f", usr.rating), fontSize = 11.sp, color = Color.Gray)
                    }

                    Switch(
                        checked = !usr.isBanned,
                        onCheckedChange = { active ->
                            if (active) {
                                viewModel.adminUnbanUser(usr.id)
                            } else {
                                viewModel.adminBanUser(usr.id)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = SafeGreen, checkedTrackColor = SafeGreen.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

// Admin Listings Audit using Gemini AI (displays scam warnings report)
@Composable
fun AdminListingsAuditPanel(listings: List<ListingEntity>, viewModel: BuySafeViewModel) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(listings) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedMd,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Category: ${item.category} | Seller: ${item.sellerName}", fontSize = 11.sp, color = Color.Gray)
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = when (item.aiScamStatus) {
                                "SAFE" -> SafeGreen.copy(alpha = 0.12f)
                                "SUSPICIOUS" -> Color(0xFFF57C00).copy(alpha = 0.12f)
                                "HIGH_RISK" -> RiskRed.copy(alpha = 0.12f)
                                else -> Color.Gray.copy(alpha = 0.12f)
                            }
                        ) {
                            Text(
                                text = "Risk: ${item.aiScamScore}%",
                                color = when (item.aiScamStatus) {
                                    "SAFE" -> SafeGreen
                                    "SUSPICIOUS" -> Color(0xFFF57C00)
                                    "HIGH_RISK" -> RiskRed
                                    else -> Color.Gray
                                },
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(item.aiScamAnalysis, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.adminScanListingAI(item) },
                            modifier = Modifier.height(32.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(Icons.Default.Refresh, "Rescan", modifier = Modifier.size(12.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Force AI Scan", fontSize = 10.sp)
                        }

                        // Ban seller quickly if scam score indicates high risk scam!
                        if (item.aiScamScore >= 60) {
                            Button(
                                onClick = { viewModel.adminBanUser(item.sellerId) },
                                modifier = Modifier.height(32.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RiskRed),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Default.Gavel, "Gavel", modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Ban scammer", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
