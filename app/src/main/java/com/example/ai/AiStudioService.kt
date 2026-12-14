package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.core.formatTaka
import com.example.data.model.AccountingSummary
import com.example.data.model.Product
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiStudioService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

enum class AiImageSizeOption(val label: String, val sdkSize: ImageSize) {
    K1("1K", ImageSize.SIZE_1K),
    K2("2K", ImageSize.SIZE_2K),
    K4("4K", ImageSize.SIZE_4K)
}

enum class AiAspectRatioOption(val label: String, val sdkAspect: AspectRatio) {
    SQUARE("1:1", AspectRatio.SQUARE_1x1),
    LANDSCAPE_4_3("4:3", AspectRatio.LANDSCAPE_4x3),
    LANDSCAPE_16_9("16:9", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT_9_16("9:16", AspectRatio.PORTRAIT_9x16)
}

enum class VideoAspectRatio(val label: String, val width: Int, val height: Int) {
    LANDSCAPE_16_9("16:9", 1280, 720),
    PORTRAIT_9_16("9:16", 720, 1280)
}

data class VideoMotionPlan(
    val headline: String,
    val subtitle: String,
    val badgeText: String,
    val motionStyle: String
)

class AiStudioService {

    private val primaryTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private val videoPlanSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short punchy promotional headline (max 40 chars)"),
            "subtitle" to Schema.string(description = "Brief persuasive product tagline (max 70 chars)"),
            "badgeText" to Schema.string(description = "Short badge label like NEW / BEST OFFER (max 20 chars)"),
            "motionStyle" to Schema.enumeration(
                values = listOf("ZOOM_IN", "ZOOM_OUT", "PAN_RIGHT", "PAN_LEFT"),
                description = "Camera animation direction"
            )
        )
    )

    private fun createVideoPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = videoPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryVideoPlanModel: GenerativeModel by lazy {
        createVideoPlanModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackVideoPlanModel: GenerativeModel by lazy {
        createVideoPlanModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val transientHttpStatusRegex = Regex("\\b(?:429|503|504)\\b")
    private val nonTransientHttpStatusRegex = Regex("\\b(?:400|401|403)\\b")
    private val transientPhrases = listOf(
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

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || nonTransientHttpStatusRegex.containsMatchIn(msg)) return false
            return transientHttpStatusRegex.containsMatchIn(msg) || transientPhrases.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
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
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamBusinessInsights(
        summary: AccountingSummary,
        products: List<Product>,
        lang: String
    ): Flow<String> = flow {
        val lowStockNames = products
            .filter { it.stockQuantity <= it.lowStockThreshold }
            .take(5)
            .joinToString(", ") { "${it.name} (${it.stockQuantity})" }
            .ifBlank { "None" }

        val languageInstruction = if (lang == "en") {
            "Respond in clear, concise English."
        } else {
            "Respond in clear, natural Bengali (বাংলা)."
        }

        val prompt = """
            You are a smart Bangladeshi retail accounting advisor for 'ব্যবসা হিসাব PRO BD'.
            $languageInstruction
            Analyze these live metrics and give 3 actionable bullet points (inventory, cashflow/dues, and profit growth):
            - Total Sales: ${formatTaka(summary.totalSales)}
            - Total Purchase: ${formatTaka(summary.totalPurchase)}
            - Cost of Goods Sold: ${formatTaka(summary.totalCogs)}
            - Gross Profit: ${formatTaka(summary.grossProfit)}
            - Business Expenses: ${formatTaka(summary.totalExpenses)}
            - Net Profit: ${formatTaka(summary.netProfit)}
            - Customer Receivable: ${formatTaka(summary.totalReceivable)}
            - Supplier Payable: ${formatTaka(summary.totalPayable)}
            - Low Stock Items: $lowStockNames
        """.trimIndent()

        val text = runWithFallback { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buf.append(delta)
                }
            }
            buf.toString()
        }
        emit(text)
    }

    suspend fun generateProductOrPromoImage(
        promptText: String,
        imageSize: AiImageSizeOption,
        aspectRatio: AiAspectRatioOption
    ): Bitmap {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio.sdkAspect)
                .setImageSize(imageSize.sdkSize)
                .build()
        }

        suspend fun invokeModel(modelName: String): Bitmap {
            val model = Firebase.ai.generativeModel(
                modelName = modelName,
                generationConfig = config
            )
            val response = withTimeout(IMAGE_TIMEOUT_MS) {
                model.generateContent(promptText)
            }
            val bitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
            return bitmap ?: throw IllegalStateException("No image was returned by $modelName.")
        }

        return try {
            invokeModel("gemini-nano-banana-3")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message.orEmpty().lowercase()
            val isModelUnavailable = "not found" in msg || "404" in msg || "unsupported model" in msg || "not supported" in msg
            if (isModelUnavailable) {
                Log.w(TAG, "gemini-nano-banana-3 unavailable; retrying with gemini-nano-banana-2.1", e)
                invokeModel("gemini-nano-banana-2.1")
            } else {
                throw e
            }
        }
    }

    suspend fun planPromoVideoFromPhoto(
        photo: Bitmap,
        userPrompt: String,
        lang: String
    ): VideoMotionPlan {
        val langNote = if (lang == "en") "Write headline/subtitle/badgeText in English." else "Write headline/subtitle/badgeText in Bengali (বাংলা) or clean Banglish."
        val jsonStr = runWithFallback(primaryVideoPlanModel, fallbackVideoPlanModel) { model ->
            val buf = StringBuilder()
            val input = content {
                image(photo)
                text(
                    "Create a short e-commerce promotional video overlay plan for this product photo. " +
                        "$langNote User animation request: ${userPrompt.ifBlank { "Highlight product quality with smooth motion" }}"
                )
            }
            model.generateContentStream(input).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        if (jsonStr.isBlank()) {
            throw IllegalStateException("Model returned an empty motion plan.")
        }
        val obj = JSONObject(jsonStr)
        return VideoMotionPlan(
            headline = obj.optString("headline", "বিশেষ অফার!"),
            subtitle = obj.optString("subtitle", "সেরা মান ও সাশ্রয়ী মূল্যে আজই অর্ডার করুন"),
            badgeText = obj.optString("badgeText", "PRO OFFER"),
            motionStyle = obj.optString("motionStyle", "ZOOM_IN")
        )
    }
}
