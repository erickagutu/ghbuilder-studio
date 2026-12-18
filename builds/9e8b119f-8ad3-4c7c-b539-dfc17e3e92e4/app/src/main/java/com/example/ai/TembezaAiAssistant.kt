package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TembezaAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    "deadline exceeded",
)

data class ParsedShoppingPlan(
    val normalizedItems: List<String>,
    val suggestedBrands: String,
    val estimatedBudgetKes: Long,
    val shopperTip: String
)

class TembezaAiAssistant {
    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are the Tembeza Chap Chap assistant for a Kenyan super app (rides, food, groceries, parcels, courier). " +
                        "Always use Kenyan Shillings (KES) and Kenyan context (Nairobi, Mombasa, Kisumu, M-Pesa). " +
                        "Be concise, helpful, and accurate. You NEVER approve payments, issue refunds, change wallet balances, or override admin decisions."
                )
            }
        )

    private val shoppingSchema = Schema.obj(
        properties = mapOf(
            "normalizedItems" to Schema.array(
                items = Schema.string(),
                description = "Clean bullet items with quantities for a Kenyan personal shopper"
            ),
            "suggestedBrands" to Schema.string(description = "Recommended popular Kenyan supermarket brands"),
            "estimatedBudgetKes" to Schema.integer(description = "Estimated total budget in KES"),
            "shopperTip" to Schema.string(description = "Practical substitution or quality check note")
        )
    )

    private fun createShoppingModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = shoppingSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        createChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryShoppingModel by lazy {
        createShoppingModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackShoppingModel by lazy {
        createShoppingModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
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
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun askSupportStream(prompt: String): Flow<String> = flow {
        val fullResponse = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                }
            }
            sb.toString()
        }
        if (fullResponse.isBlank()) {
            throw IllegalStateException("AI assistant returned an empty response.")
        }
        emit(fullResponse)
    }

    suspend fun interpretShoppingList(rawNotes: String, storeName: String): Result<ParsedShoppingPlan> =
        try {
            val prompt = "Parse this Kenyan personal shopping note for $storeName into structured items, popular local brands, estimated KES total, and a shopper tip:\n$rawNotes"
            val jsonString = runWithFallback(primaryShoppingModel, fallbackShoppingModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonString.isBlank()) {
                Result.failure(IllegalStateException("Model returned empty shopping plan."))
            } else {
                val json = JSONObject(jsonString)
                val itemsArray = json.getJSONArray("normalizedItems")
                val items = (0 until itemsArray.length()).map { itemsArray.getString(it) }
                Result.success(
                    ParsedShoppingPlan(
                        normalizedItems = items,
                        suggestedBrands = json.optString("suggestedBrands", "Any quality local brand"),
                        estimatedBudgetKes = json.optLong("estimatedBudgetKes", 1500L),
                        shopperTip = json.optString("shopperTip", "Confirm price with customer before exceeding cap.")
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Shopping list interpretation timed out", e)
            Result.failure(IllegalStateException("AI shopping interpreter timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Shopping list interpretation failed", e)
            Result.failure(e)
        }
}
