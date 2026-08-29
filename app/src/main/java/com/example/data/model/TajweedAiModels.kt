package com.example.data.model

import com.squareup.moshi.JsonClass

/**
 * Structured data representation for real-time AI Tajweed guidance and phonetic instruction.
 */
@JsonClass(generateAdapter = true)
data class TajweedAiGuidance(
    val ruleType: TajweedRuleType,
    val ruleName: String,
    val arabicName: String,
    val arabicContext: String? = null,
    val explanation: String,
    val phoneticGuidance: String,
    val timingAndDuration: String,
    val makhrajPoint: String = "",
    val commonMistakes: List<String> = emptyList(),
    val practiceDrill: String = "",
    val isAiGenerated: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Raw structured JSON response format requested from the Gemini model.
 */
@JsonClass(generateAdapter = true)
data class RawTajweedAiResponse(
    val ruleName: String = "",
    val arabicName: String = "",
    val explanation: String = "",
    val phoneticGuidance: String = "",
    val makhrajPoint: String = "",
    val timingAndDuration: String = "",
    val commonMistakes: List<String> = emptyList(),
    val practiceDrill: String = ""
)

/**
 * Sealed class representing the UI state for real-time Tajweed AI analysis.
 */
sealed class TajweedAiUiState {
    object Idle : TajweedAiUiState()
    data class Loading(val ruleName: String, val contextWord: String? = null) : TajweedAiUiState()
    data class Success(val guidance: TajweedAiGuidance) : TajweedAiUiState()
    data class Error(val message: String, val fallbackGuidance: TajweedAiGuidance? = null) : TajweedAiUiState()
}
