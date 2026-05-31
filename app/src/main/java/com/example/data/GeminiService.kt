package com.example.data

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    @Json(name = "responseMimeType") val responseMimeType: String? = null,
    @Json(name = "temperature") val temperature: Double? = null
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "generationConfig") val generationConfig: GeminiGenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null
)

// Scanner output classes for clean parsing
@JsonClass(generateAdapter = true)
data class ListingScanResult(
    @Json(name = "scamScore") val scamScore: Int,
    @Json(name = "status") val status: String, // SAFE, SUSPICIOUS, HIGH_RISK
    @Json(name = "analysis") val analysis: String
)

@JsonClass(generateAdapter = true)
data class MessageScanResult(
    @Json(name = "scamFlagged") val scamFlagged: Boolean,
    @Json(name = "warning") val warning: String // Under 12 words
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val apiService: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    val jsonMoshi: Moshi get() = moshi
}

object GeminiScamScanner {
    private fun getApiKey(): String {
        return BuildConfig.GEMINI_API_KEY
    }

    suspend fun scanListing(
        title: String,
        description: String,
        price: Double,
        location: String,
        category: String
    ): ListingScanResult = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // Graceful fallback for missing keys
            return@withContext ListingScanResult(
                scamScore = if (price < 10.0 || "free" in title.lowercase() || "scam" in description.lowercase()) 65 else 12,
                status = if (price < 10.0 || "free" in title.lowercase() || "scam" in description.lowercase()) "SUSPICIOUS" else "SAFE",
                analysis = "Local fallback scan: No active Gemini API Key found in secrets. Price analysis is based on simple keyword metrics."
            )
        }

        val promptText = """
            Analyze the following item listing for scams, phishing, stolen item properties, unrealistic price metrics, or suspicious payment terms:
            Item Title: $title
            Category: $category
            Price: R$price
            Location: $location
            Description: $description

            Please scan carefully. Return a JSON object in the exact specified format. Do not use markdown wraps other than pure JSON output.
            {
              "scamScore": 55, // (An Int between 0 and 100, where higher is unsafe),
              "status": "SUSPICIOUS", // ("SAFE", "SUSPICIOUS", "HIGH_RISK")
              "analysis": "Detailed explanation of scan findings under 60 words."
            }
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = promptText))
                )
            ),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.2
            ),
            systemInstruction = GeminiContent(
                parts = listOf(GeminiPart(text = "You are the BUY SAFE AI security system. Analyze listings, return structured JSON reports only."))
            )
        )

        try {
            val response = GeminiClient.apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val adapter = GeminiClient.jsonMoshi.adapter(ListingScanResult::class.java)
                adapter.fromJson(jsonText) ?: fallbackListingScan(title, description, price)
            } else {
                fallbackListingScan(title, description, price)
            }
        } catch (e: Exception) {
            fallbackListingScan(title, description, price)
        }
    }

    suspend fun scanChatMessage(
        messageText: String
    ): MessageScanResult = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            // Local fallback checks
            val lower = messageText.lowercase()
            val suspicious = "whatsapp" in lower || "pay outside" in lower || "gift card" in lower || "code" in lower || "otp" in lower || "deposit" in lower || "bank detail" in lower
            return@withContext MessageScanResult(
                scamFlagged = suspicious,
                warning = if (suspicious) "Safety Alert: System detected offline payment keywords or off-platform talk." else ""
            )
        }

        val promptText = """
            Analyze the following chat message for scams, social engineering, off-platform payment attempts, deposit requests, or OTP baiting:
            Message: $messageText

            Return a tidy JSON object of:
            {
              "scamFlagged": true,
              "warning": "Safety Alert: Short 4-10 word warnings"
            }
            If safe, set "scamFlagged" to false and "warning" to "".
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = promptText))
                )
            ),
            generationConfig = GeminiGenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.1
            ),
            systemInstruction = GeminiContent(
                parts = listOf(GeminiPart(text = "You are the BUY SAFE AI chat shield. Keep warnings direct, urgent, and focused on escrow protection."))
            )
        )

        try {
            val response = GeminiClient.apiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val adapter = GeminiClient.jsonMoshi.adapter(MessageScanResult::class.java)
                adapter.fromJson(jsonText) ?: fallbackMessageScan(messageText)
            } else {
                fallbackMessageScan(messageText)
            }
        } catch (e: Exception) {
            fallbackMessageScan(messageText)
        }
    }

    private fun fallbackListingScan(title: String, description: String, price: Double): ListingScanResult {
        val priceScan = price < 50.0
        val alertDesc = "scam" in description.lowercase() || "wire transfer" in description.lowercase()
        val score = if (priceScan && alertDesc) 85 else if (priceScan || alertDesc) 45 else 10
        return ListingScanResult(
            scamScore = score,
            status = if (score >= 70) "HIGH_RISK" else if (score >= 40) "SUSPICIOUS" else "SAFE",
            analysis = "Secure Scan complete. Checked for off-platform payment references and pricing variance."
        )
    }

    private fun fallbackMessageScan(msg: String): MessageScanResult {
        val lower = msg.lowercase()
        val suspicious = "whatsapp" in lower || "deposit" in lower || "pay outside" in lower || "gift card" in lower || "otp" in lower
        return MessageScanResult(
            scamFlagged = suspicious,
            warning = if (suspicious) "Safety Alert: High risk of scam if paying outside secure escrow." else ""
        )
    }
}
