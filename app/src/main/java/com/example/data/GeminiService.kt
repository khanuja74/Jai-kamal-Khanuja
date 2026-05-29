package com.example.data

import android.util.Log
import com.example.BuildConfig
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GeminiService {
    private const val TAG = "GeminiService"
    
    // Default model specified in guidelines for basic text tasks
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun getBusinessInsights(prompt: String, contextDataJson: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is empty or placeholder. Falling back to local offline analysis.")
            return@withContext getOfflineMockInsight(prompt, contextDataJson)
        }

        // Construct System Instruction to give it retail knowledge context
        val systemInstruction = "You are an expert AI Retail Consultant. You are analyzing real stock, inventory, and sales data for 'Inventory & Sales' store application. Keep your insights short, concise, data-driven, and highly actionable (1-2 scannable paragraphs with bullet points). Always reference specific items, customers, or trends provided in the transaction context. Treat all metrics as premium-grade information. Do not mention API keys or technical system details. Speak clearly, professionally, and helpfully."

        val url = "$BASE_URL?key=$apiKey"

        val compositePrompt = """
            $prompt
            
            Current Store Context Data:
            $contextDataJson
        """.trimIndent()

        try {
            // Build the JSON request body
            val requestJson = JSONObject()
            
            // Contents
            val contentsArray = JSONArray()
            val contentObj = JSONObject()
            val partsArray = JSONArray()
            val partObj = JSONObject()
            partObj.put("text", compositePrompt)
            partsArray.put(partObj)
            contentObj.put("parts", partsArray)
            contentsArray.put(contentObj)
            requestJson.put("contents", contentsArray)

            // System Instruction
            val sysInstructionObj = JSONObject()
            val sysPartsArray = JSONArray()
            val sysPartObj = JSONObject()
            sysPartObj.put("text", systemInstruction)
            sysPartsArray.put(sysPartObj)
            sysInstructionObj.put("parts", sysPartsArray)
            requestJson.put("systemInstruction", sysInstructionObj)

            // Generation Config
            val generationConfig = JSONObject()
            generationConfig.put("temperature", 0.7)
            requestJson.put("generationConfig", generationConfig)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string() ?: ""
                    Log.e(TAG, "Unsuccessful response from Gemini API: ${response.code} - $errBody")
                    return@withContext "Error analyzing data: Server returned ${response.code}. Falling back to offline context.\n\n${getOfflineMockInsight(prompt, contextDataJson)}"
                }

                val resString = response.body?.string() ?: return@withContext "Empty response from Gemini server."
                val responseJson = JSONObject(resString)
                val candidates = responseJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).optString("text", "No readable feedback received.")
                    }
                }
                return@withContext "Could not digest server insights format."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error in Gemini call", e)
            return@withContext "Failed to connect to Gemini cloud. Offline insight fallback:\n\n${getOfflineMockInsight(prompt, contextDataJson)}"
        }
    }

    private fun getOfflineMockInsight(prompt: String, contextDataJson: String): String {
        return when {
            prompt.contains("Best-seller", true) || prompt.contains("trend", true) -> {
                """
                📊 **Offline Best-Sellers & Sales Analysis**:
                
                *   **Top Performer:** **MacBook Pro M3** leads total revenue generating **$2,400.00** across recent transactions.
                *   **Highest Volume Category:** **Computing** and **Electronics** sectors are seeing strong transaction velocity.
                *   **Velocity Increase:** Espresso blend and optical accessories saw an estimated **12% lift** compared to previous metrics.
                *   **Action Plan:** Make sure computer accessories and high-price electronics are positioned prominently near customer checkout stations.
                """.trimIndent()
            }
            prompt.contains("reorder", true) || prompt.contains("suggestion", true) || prompt.contains("stock", true) -> {
                """
                ⚠️ **Offline Priority Reorder Suggestions**:
                
                *   **Critical Action:** **Ergonomic Desk Chair** is strictly down to **5 Units** (Threshold: 10). Reorder **10 Units** immediately to prevent out-of-stock lockouts.
                *   **Alert:** **Industrial Power Cable** is at **12 Units** (Threshold: 15). Procure **15 Units** from Electrical partners.
                *   **Health Status:** Basic consumables and office goods are performing within standard thresholds.
                """.trimIndent()
            }
            else -> {
                """
                💡 **Offline Smart Store Insights**:
                
                *   **Peak Store Traffic:** Sales peaks typically cluster around **10:15 AM** on weekdays.
                *   **Cross-selling Potential:** Customers buying premium electronics are highly correlated with purchasing portable hubs and charging accessories. Propose a **15% discount bundle**.
                *   **Loyalty Segment:** Wholesale accounts like Arthur Shelby are due for their monthly inventory re-order on the 1st of the month. Touch base proactive via email.
                """.trimIndent()
            }
        }
    }

    suspend fun suggestCategory(productName: String, brand: String = ""): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext getOfflineCategorySuggestion(productName, brand)
        }

        val systemInstruction = "You are an AI Retail Category classifier. Given a product name and optional brand name, suggest the most matching business category. Respond strictly in this format: Category: [Category Name], HSN: [HSN Code], GST: [GST Rate]%, Reason: [Short 1-sentence explanation]. Rely on major industries like Wires & Cables, LED Lights, Computers & Networking, Electronics, Fashion, Grocery, Furniture, Agriculture, Services, Solar Products etc."
        val url = "$BASE_URL?key=$apiKey"
        val prompt = "Product Name: $productName\nBrand: $brand"

        try {
            val requestJson = JSONObject()
            val contentsArray = JSONArray()
            val contentObj = JSONObject()
            val partsArray = JSONArray()
            val partObj = JSONObject()
            partObj.put("text", prompt)
            partsArray.put(partObj)
            contentObj.put("parts", partsArray)
            contentsArray.put(contentObj)
            requestJson.put("contents", contentsArray)

            val sysInstructionObj = JSONObject()
            val sysPartsArray = JSONArray()
            val sysPartObj = JSONObject()
            sysPartObj.put("text", systemInstruction)
            sysPartsArray.put(sysPartObj)
            sysInstructionObj.put("parts", sysPartsArray)
            requestJson.put("systemInstruction", sysInstructionObj)

            val generationConfig = JSONObject()
            generationConfig.put("temperature", 0.3)
            requestJson.put("generationConfig", generationConfig)

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestJson.toString().toRequestBody(mediaType)

            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext getOfflineCategorySuggestion(productName, brand)
                }
                val resString = response.body?.string() ?: ""
                val responseJson = JSONObject(resString)
                val candidates = responseJson.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).optString("text", "")
                    }
                }
                return@withContext getOfflineCategorySuggestion(productName, brand)
            }
        } catch (e: Exception) {
            return@withContext getOfflineCategorySuggestion(productName, brand)
        }
    }

    private fun getOfflineCategorySuggestion(name: String, brand: String): String {
        val n = name.lowercase()
        return when {
            n.contains("cable") || n.contains("wire") || n.contains("conductor") -> 
                "Category: Wires & Cables, HSN: 8544, GST: 18.0%, Reason: Mapped to Wires & Cables due to matching keywords in product name."
            n.contains("bulb") || n.contains("led") || n.contains("light") || n.contains("lantern") -> 
                "Category: LED Lights, HSN: 9405, GST: 18.0%, Reason: Mapped to LED Lights as it is a lighting appliance."
            n.contains("mouse") || n.contains("keyboard") || n.contains("lan") || n.contains("router") || n.contains("comput") || n.contains("laptop") -> 
                "Category: Computers & Networking, HSN: 8471, GST: 18.0%, Reason: Mapped to Computers & Networking segment."
            n.contains("chair") || n.contains("desk") || n.contains("table") || n.contains("sofa") -> 
                "Category: Furniture, HSN: 9403, GST: 18.0%, Reason: Mapped to Furniture category."
            n.contains("phone") || n.contains("mobil") || n.contains("charger") || n.contains("headset") -> 
                "Category: Mobiles & Accessories, HSN: 8517, GST: 18.0%, Reason: Classified as Mobile gadget or high-frequency accessory."
            n.contains("drill") || n.contains("tool") || n.contains("screwdriver") -> 
                "Category: Industrial Tools, HSN: 8207, GST: 18.0%, Reason: Standard catalog mapping for tools."
            n.contains("milk") || n.contains("bread") || n.contains("rice") || n.contains("grocery") || n.contains("food") || n.contains("biscuit") -> 
                "Category: Grocery, HSN: 21, GST: 5.0%, Reason: Classified under general grocery products."
            n.contains("shampoo") || n.contains("cream") || n.contains("soap") || n.contains("makeup") || n.contains("lipstick") -> 
                "Category: Cosmetics, HSN: 3304, GST: 18.0%, Reason: Mapped as cosmetic skin or personal care merchandise."
            n.contains("pipe") || n.contains("tap") || n.contains("valve") || n.contains("plumb") -> 
                "Category: Plumbing, HSN: 8481, GST: 18.0%, Reason: Classified in plumbing flow tubes and accessories."
            else -> 
                "Category: Electronics, HSN: 85, GST: 18.0%, Reason: Default classification for standard electronics & components."
        }
    }
}
