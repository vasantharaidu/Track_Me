package com.example.trackme.model
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BudgetItem(
    val id: String? = null,
    @SerialName("user_id") val userId: String = "default_user",
    val category: String,
    @SerialName("limit_amount") val limitAmount: Double,
    @SerialName("color_hex") val colorHex: String = "#10B981"
)

@Serializable
data class ExpenseItem(
    val id: String? = null,
    @SerialName("user_id") val userId: String = "default_user",
    val title: String,
    val category: String,
    val amount: Double,
    @SerialName("spent_at") val spentAt: String = "2026-12-11"
)

@Serializable
data class AppConfig(
    val id: String = "main_config",
    @SerialName("app_title") val appTitle: String = "Track me",
    @SerialName("primary_color") val primaryColor: String = "#0F766E",
    @SerialName("currency_symbol") val currencySymbol: String = "₹",
    @SerialName("show_mini_game") val showMiniGame: Boolean = true
)

data class ChatMessage(val sender: String, val text: String)
