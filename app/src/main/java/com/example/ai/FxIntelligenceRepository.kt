package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Tool
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

data class GroundedSource(
    val title: String,
    val uri: String
)

data class GroundedFxBrief(
    val query: String,
    val summary: String,
    val sources: List<GroundedSource>,
    val searchWidgetHtml: String?
)

sealed interface FxIntelligenceUiState {
    data object Idle : FxIntelligenceUiState
    data class Loading(val query: String) : FxIntelligenceUiState
    data class Success(val brief: GroundedFxBrief) : FxIntelligenceUiState
    data class Error(val message: String) : FxIntelligenceUiState
}

/**
 * Provides live macroeconomic, central bank policy, and FX corridor intelligence
 * grounded in real-time Google Search results via Firebase AI Logic.
 */
class FxIntelligenceRepository {
    companion object {
        private const val TAG = "FxIntelligenceRepo"
        private const val MODEL_NAME = "gemini-4-hydrogen"
    }

    private val searchGroundedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            tools = listOf(Tool.googleSearch())
        )
    }

    suspend fun fetchMarketIntelligence(userTopic: String): Result<GroundedFxBrief> {
        return try {
            val prompt = buildString {
                appendLine("You are an institutional FX & Central Bank research analyst for Rate to Rate Global.")
                appendLine("Use Google Search to retrieve up-to-date, factual information on: $userTopic")
                appendLine("Provide a concise, structured 3-to-5 bullet executive brief covering:")
                appendLine("1. Latest central bank policy rates, official reference rate developments, or spot market drivers.")
                appendLine("2. Key macro catalysts (inflation, trade balance, reserve liquidity, or USD/commodity trends).")
                appendLine("3. Practical risk note for cross-border trade or FX treasury desks.")
                appendLine("Keep it crisp, factual, and free of speculation.")
            }

            val response = withTimeout(60_000L) {
                searchGroundedModel.generateContent(prompt)
            }

            val text = response.text?.trim()
            if (text.isNullOrEmpty()) {
                return Result.failure(IllegalStateException("Gemini returned an empty market brief."))
            }

            val groundingMetadata = response.candidates.firstOrNull()?.groundingMetadata
            val searchWidgetHtml = groundingMetadata?.searchEntryPoint?.renderedContent
            val sources = groundingMetadata?.groundingChunks
                ?.mapNotNull { chunk ->
                    val web = chunk.web
                    val uri = web?.uri
                    if (!uri.isNullOrBlank()) {
                        GroundedSource(
                            title = web.title?.takeIf { it.isNotBlank() } ?: uri,
                            uri = uri
                        )
                    } else null
                }
                ?.distinctBy { it.uri }
                .orEmpty()

            Result.success(
                GroundedFxBrief(
                    query = userTopic,
                    summary = text,
                    sources = sources,
                    searchWidgetHtml = searchWidgetHtml
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Google Search grounded FX intelligence timed out", e)
            Result.failure(Exception("Request timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch grounded FX intelligence", e)
            Result.failure(Exception(e.localizedMessage ?: "Unable to fetch search-grounded FX brief."))
        }
    }
}
