package com.raithabharosa.hub.data.model

data class FarmAdviceContext(
    val cropKey: String,
    val languageTag: String,
    val soilMoisture: Int,
    val sowingIndex: Int,
    val weatherSignal: WeatherSignal,
    val weatherLabel: String,
    val nitrogen: Int,
    val phosphorus: Int,
    val potassium: Int,
    val hasStoredLog: Boolean,
)

data class AiAdvice(
    val text: String,
    val alert: ChatAlert? = null,
)

data class ChatAlert(
    val title: String,
    val summary: String,
)

data class ChatMessage(
    val id: Long,
    val role: ChatRole,
    val text: String,
    val alert: ChatAlert? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val senderId: String = "",
    val syncKey: String? = null,
)

enum class ChatRole {
    USER,
    ASSISTANT,
}

enum class AgricultureQuickAction {
    SOWING_ADVICE,
    RAIN_WARNING,
    FERTILIZER_DOSE,
}

enum class WeatherSignal {
    RAIN,
    SUN,
    CLOUD,
}

data class ChatDaySection(
    val dateHeader: String,
    val messages: List<ChatMessage>,
)

data class FirebaseFieldData(
    val moisture: Float = 0f,
    val sowingIndex: Int = 0,
    val nitrogen: Int = 0,
    val phosphorus: Int = 0,
    val potassium: Int = 0,
    val weatherSignal: String = "",
    val updatedAt: Long = 0L,
)

data class FirebaseFarmerProfile(
    val name: String = "",
    val languageTag: String = "",
    val primaryCrop: String = "",
    val updatedAt: Long = 0L,
)

data class FirebaseChatRecord(
    val text: String = "",
    val sender: String = "farmer",
    val senderId: String = "",
    val timestamp: Long = 0L,
    val alertTitle: String? = null,
    val alertSummary: String? = null,
)

data class CropLog(
    val seasonLabel: String = "",
    val cropKey: String = "",
    val yieldSummary: String = "",
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)
