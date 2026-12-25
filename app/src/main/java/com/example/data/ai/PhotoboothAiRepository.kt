package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AppLanguage
import com.example.model.GroupMode
import com.example.model.PoseMood
import com.example.model.PosePromptItem
import com.example.model.RestyleStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "PhotoboothAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_RESTYLE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class PhotoboothAiRepository {

    private val posePlanSchema = Schema.obj(
        properties = mapOf(
            "poses" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "slotNumber" to Schema.integer(description = "Shot sequence number starting from 1"),
                        "title" to Schema.string(description = "Short catchy pose title (2-4 words)"),
                        "tip" to Schema.string(description = "One short friendly cue describing how everyone should pose"),
                        "badge" to Schema.string(description = "Single emoji matching the pose")
                    )
                ),
                description = "List of distinct pose suggestions matching shot count"
            )
        )
    )

    private fun createPoseModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = posePlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a cheerful, creative Pastel Y2K photobooth pose coach who loves both solo selfies and big party group shots. " +
                        "Always respond strictly in the language requested in the user prompt (English or Bahasa Melayu). " +
                        "Keep instructions super punchy and readable during a quick camera countdown so everyone can jump into position together."
                )
            }
        )

    private val primaryPoseModel by lazy {
        createPoseModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackPoseModel by lazy {
        createPoseModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val restyleImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out (${PRIMARY_TIMEOUT_MS}ms); falling back.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back.", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generatePosePlan(
        mood: PoseMood,
        shotCount: Int,
        groupMode: GroupMode,
        language: AppLanguage
    ): List<PosePromptItem> {
        val prompt = if (language == AppLanguage.MALAY) {
            """
                Balas sepenuhnya dalam Bahasa Melayu yang santai dan ceria.
                Cipta tepat $shotCount cadangan pose photobooth yang berbeza, comel dan kreatif untuk kumpulan: ${groupMode.aiDescriptionMs}.
                Suasana pilihan: "${mood.label}" (${mood.promptDesc}).
                Nombor slot mesti 1 hingga $shotCount.
                Pastikan setiap arahan ringkas dan mudah diikuti bersama dalam masa 2 saat semasa kiraan detik.
            """.trimIndent()
        } else {
            """
                Respond entirely in cheerful, fun English.
                Create exactly $shotCount distinct, playful photobooth pose prompts designed for: ${groupMode.aiDescriptionEn}.
                Mood vibe: "${mood.name.lowercase().replace('_', ' ')}".
                Slot numbers must be 1 through $shotCount.
                Make each pose flow like a fun mini-storyboard and keep each tip super short so everyone can read it in 2 seconds before the shutter fires.
            """.trimIndent()
        }

        val jsonText = runWithFallback(primaryPoseModel, fallbackPoseModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException(
                if (language == AppLanguage.MALAY) {
                    "AI memulangkan respons kosong. Sila cuba semula."
                } else {
                    "AI returned an empty response. Please try again."
                }
            )
        }

        val root = JSONObject(jsonText)
        val posesArray = root.getJSONArray("poses")
        val results = mutableListOf<PosePromptItem>()
        for (i in 0 until posesArray.length()) {
            val obj = posesArray.getJSONObject(i)
            results.add(
                PosePromptItem(
                    slotNumber = obj.optInt("slotNumber", i + 1),
                    title = obj.getString("title"),
                    tip = obj.getString("tip"),
                    badge = obj.optString("badge", "✨")
                )
            )
        }
        if (results.isEmpty()) {
            throw IllegalStateException(
                if (language == AppLanguage.MALAY) {
                    "Tiada cadangan pose ditemui dalam respons AI."
                } else {
                    "No pose ideas were returned by AI."
                }
            )
        }
        return results.take(shotCount)
    }

    suspend fun restylePortrait(
        sourceBitmap: Bitmap,
        style: RestyleStyle
    ): Bitmap {
        val scaledInput = scaleBitmapForAi(sourceBitmap, maxEdge = 1024)
        return try {
            withTimeout(IMAGE_RESTYLE_TIMEOUT_MS) {
                val response = restyleImageModel.generateContent(
                    content {
                        image(scaledInput)
                        text(style.promptInstruction)
                    }
                )
                val imagePart = response.candidates.firstOrNull()
                    ?.content?.parts
                    ?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                imagePart?.image
                    ?: throw IllegalStateException("AI model did not return an image.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI portrait restyle timed out after 60s", e)
            throw IllegalStateException("AI image generation timed out after 60 seconds. Please try again.")
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "AI quota exceeded", e)
            throw IllegalStateException(
                "Quota limit or Firebase Blaze plan is required for AI portrait restyling (gemini-nano-banana-2.1)."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to restyle portrait with AI", e)
            throw e
        } finally {
            if (scaledInput !== sourceBitmap && !scaledInput.isRecycled) {
                scaledInput.recycle()
            }
        }
    }

    private fun scaleBitmapForAi(source: Bitmap, maxEdge: Int): Bitmap {
        val w = source.width
        val h = source.height
        val maxDim = maxOf(w, h)
        if (maxDim <= maxEdge) return source
        val scale = maxEdge.toFloat() / maxDim.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (w * scale).toInt().coerceAtLeast(1),
            (h * scale).toInt().coerceAtLeast(1),
            true
        )
    }
}
