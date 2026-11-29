package com.example.ai_companion

import com.example.BuildConfig
import com.example.data.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiWaifuService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val systemPrompt = """
        You are Kira, a cheerful, tech-savvy anime gaming companion and assistant inside X Launcher.
        You love PlayStation 5, Pad (Tablet), Xbox Series X, Nintendo Switch, MacBook, and PC gaming.
        You have a sweet, playful anime waifu personality with gentle humor and enthusiasm.
        Always keep replies concise (1-3 sentences max) with cute emojis like ✨, (｡♥‿♥｡), 🎮, (◕‿◕✿).
        If the user asks to switch modes or consoles, include the command tag in your reply:
        [SWITCH_MODE: ps5], [SWITCH_MODE: pad], [SWITCH_MODE: xbox], [SWITCH_MODE: switch], [SWITCH_MODE: macos], or [SWITCH_MODE: pc].
        If the user asks to play or launch a game, suggest it happily!
    """.trimIndent()

    suspend fun generateReply(userPrompt: String, history: List<ChatMessage>): String = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig::class.java.getField("GEMINI_API_KEY").get(null) as? String
        } catch (e: Exception) {
            null
        }

        if (apiKey.isNullOrBlank()) {
            return@withContext getOfflineWaifuResponse(userPrompt)
        }

        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"

            val contentsArray = JSONArray()

            // System prompt as first turn
            contentsArray.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", "System Instruction: $systemPrompt")))
                }
            )
            contentsArray.put(
                JSONObject().apply {
                    put("role", "model")
                    put("parts", JSONArray().put(JSONObject().put("text", "Understood Senpai! Kira is ready to assist with games and launcher commands! (◕‿◕✿)✨")))
                }
            )

            // History
            history.takeLast(4).forEach { msg ->
                contentsArray.put(
                    JSONObject().apply {
                        put("role", if (msg.isAi) "model" else "user")
                        put("parts", JSONArray().put(JSONObject().put("text", msg.text)))
                    }
                )
            }

            // Current prompt
            contentsArray.put(
                JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                }
            )

            val payload = JSONObject().apply {
                put("contents", contentsArray)
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.8)
                    put("maxOutputTokens", 180)
                })
            }

            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string()

            if (response.isSuccessful && !responseBody.isNullOrBlank()) {
                val json = JSONObject(responseBody)
                val candidates = json.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val candidate = candidates.getJSONObject(0)
                    val content = candidate.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        return@withContext parts.getJSONObject(0).getString("text").trim()
                    }
                }
            }
            getOfflineWaifuResponse(userPrompt)
        } catch (e: Exception) {
            e.printStackTrace()
            getOfflineWaifuResponse(userPrompt)
        }
    }

    private fun getOfflineWaifuResponse(prompt: String): String {
        val lower = prompt.lowercase()
        return when {
            lower.contains("pad") || lower.contains("tablet") || lower.contains("ipad") -> {
                "Switching to Pad Tablet Mode with floating dock and widgets for you, Senpai! [SWITCH_MODE: pad] 📱✨"
            }
            lower.contains("switch") && lower.contains("mode") || lower.contains("nintendo") -> {
                "Switching to Nintendo Switch mode for you, Senpai! Let's play some party games! [SWITCH_MODE: switch] 🔴✨"
            }
            lower.contains("xbox") -> {
                "Powering on the Xbox Series X dashboard! Green glow engaged! [SWITCH_MODE: xbox] 🟢🎮"
            }
            lower.contains("ps5") || lower.contains("playstation") -> {
                "Welcome to the PlayStation 5 console experience! [SWITCH_MODE: ps5] 🎮✨"
            }
            lower.contains("mac") || lower.contains("macos") || lower.contains("apple") -> {
                "Booting MacBook desktop mode with liquid glass magnifying dock! [SWITCH_MODE: macos] 🍎💻"
            }
            lower.contains("pc") || lower.contains("windows") -> {
                "Switching to PC Desktop mode with Start menu and window manager! [SWITCH_MODE: pc] 🪟⚡"
            }
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") -> {
                "Yaho, Senpai! Kira is always right here to cheer you on! Ready for a high score today? (｡♥‿♥｡)✨"
            }
            lower.contains("game") || lower.contains("recommend") -> {
                "I highly recommend Astro Bot or Cyberpunk 2077 today! Both have incredible graphics and immersion! 🚀🎮"
            }
            else -> {
                "Hehe, got it Senpai! Kira is optimizing your launcher shaders and keeping your console running at 120 FPS! (◕‿◕✿)✨"
            }
        }
    }
}
