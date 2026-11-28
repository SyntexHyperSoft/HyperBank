package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ParticleFormation(val titleRu: String, val subtitleEn: String) {
    JARVIS_ORB("Орбитальное ядро", "JARVIS ORB"),
    SPHERE("Геосфера", "GEODESIC SPHERE"),
    CUBE("Гиперкуб", "HYPER CUBE"),
    VORTEX("Квантовый портал", "MYSTIC VORTEX"),
    GALACTIC("Галактический поток", "GALACTIC STREAM"),
    PULSE("Пульс-волна", "PULSE WAVE");

    companion object {
        fun fromRaw(raw: String?): ParticleFormation =
            entries.firstOrNull { it.name == raw } ?: JARVIS_ORB
    }
}

enum class CardTier(val titleRu: String) {
    QUANTUM("Hyper Quantum"),
    OBSIDIAN("Obsidian Black"),
    VIRTUAL("Virtual Pulse");

    companion object {
        fun fromRaw(raw: String?): CardTier =
            entries.firstOrNull { it.name == raw } ?: QUANTUM
    }
}

enum class TransactionCategory(val titleRu: String) {
    TRANSFER("Перевод"),
    TOPUP("Пополнение"),
    SUBSCRIPTION("Подписка"),
    CASHBACK("Кэшбэк"),
    SHOPPING("Покупка"),
    CRYPTO("Цифровые активы");

    companion object {
        fun fromRaw(raw: String?): TransactionCategory =
            entries.firstOrNull { it.name == raw } ?: TRANSFER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Hyper User",
    val email: String = "",
    val balanceRub: Double = 0.0,
    val cashbackPoints: Long = 0L,
    val preferredFormation: String = ParticleFormation.JARVIS_ORB.name,
    val initialized: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val formation: ParticleFormation
        get() = ParticleFormation.fromRaw(preferredFormation)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(60).ifBlank { "Hyper User" },
        "email" to email.take(120),
        "balanceRub" to balanceRub.coerceIn(0.0, 1_000_000_000.0),
        "cashbackPoints" to cashbackPoints.coerceIn(0L, 10_000_000L),
        "preferredFormation" to ParticleFormation.fromRaw(preferredFormation).name,
        "initialized" to initialized,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class BankCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Hyper Quantum",
    val lastFour: String = "4829",
    val cardNumberMasked: String = "5536 91•• •••• 4829",
    val expiry: String = "11/29",
    val tier: String = CardTier.QUANTUM.name,
    val balance: Double = 0.0,
    val spendingLimit: Double = 250_000.0,
    val frozen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val cardTier: CardTier
        get() = CardTier.fromRaw(tier)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "title" to title.take(40).ifBlank { "Hyper Card" },
        "lastFour" to lastFour.take(4).padStart(4, '0'),
        "cardNumberMasked" to cardNumberMasked.take(30),
        "expiry" to expiry.take(10),
        "tier" to CardTier.fromRaw(tier).name,
        "balance" to balance.coerceIn(0.0, 1_000_000_000.0),
        "spendingLimit" to spendingLimit.coerceIn(0.0, 1_000_000_000.0),
        "frozen" to frozen,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class BankTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val category: String = TransactionCategory.TRANSFER.name,
    val amount: Double = 0.0,
    val incoming: Boolean = false,
    val cardId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val transactionCategory: TransactionCategory
        get() = TransactionCategory.fromRaw(category)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "title" to title.take(60).ifBlank { "Операция" },
        "subtitle" to subtitle.take(80),
        "category" to TransactionCategory.fromRaw(category).name,
        "amount" to amount.coerceIn(0.01, 1_000_000_000.0),
        "incoming" to incoming,
        "cardId" to cardId.take(64),
        "createdAt" to FieldValue.serverTimestamp()
    )
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
