package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.BankCard
import com.example.data.model.BankTransaction
import com.example.data.model.CardTier
import com.example.data.model.ParticleFormation
import com.example.data.model.TransactionCategory
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class HyperBankRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing HyperBank.")

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCards(userId: String): Flow<List<BankCard>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/cards"
        emitAll(
            db.collection("users").document(uid).collection("cards")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BankCard::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<BankTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BankTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProvisioned(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val userRef = db.collection("users").document(uid)
            val snapshot = userRef.get().await()
            if (snapshot.exists()) {
                return Result.success(Unit)
            }

            val cleanName = displayName.trim().take(60).ifBlank { "Hyper Client" }
            val cleanEmail = email.trim().take(120)

            val quantumCardRef = userRef.collection("cards").document("card_quantum_primary")
            val virtualCardRef = userRef.collection("cards").document("card_virtual_pulse")
            val tx1Ref = userRef.collection("transactions").document("tx_welcome_vault")
            val tx2Ref = userRef.collection("transactions").document("tx_cashback_boost")
            val tx3Ref = userRef.collection("transactions").document("tx_cloud_sync")

            val profile = UserProfile(
                userId = uid,
                displayName = cleanName,
                email = cleanEmail,
                balanceRub = 148_500.0,
                cashbackPoints = 2_450L,
                preferredFormation = ParticleFormation.JARVIS_ORB.name,
                initialized = true
            )

            val quantumCard = BankCard(
                userId = uid,
                title = "Hyper Quantum",
                lastFour = "4829",
                cardNumberMasked = "5536 91•• •••• 4829",
                expiry = "11/29",
                tier = CardTier.QUANTUM.name,
                balance = 98_500.0,
                spendingLimit = 300_000.0,
                frozen = false
            )

            val virtualCard = BankCard(
                userId = uid,
                title = "Virtual Pulse",
                lastFour = "9041",
                cardNumberMasked = "4276 38•• •••• 9041",
                expiry = "08/28",
                tier = CardTier.VIRTUAL.name,
                balance = 50_000.0,
                spendingLimit = 120_000.0,
                frozen = false
            )

            val tx1 = BankTransaction(
                userId = uid,
                title = "Активация HyperVault",
                subtitle = "Стартовый депозит • Hyper Quantum",
                category = TransactionCategory.TOPUP.name,
                amount = 150_000.0,
                incoming = true,
                cardId = quantumCardRef.id
            )

            val tx2 = BankTransaction(
                userId = uid,
                title = "HyperPoints Кэшбэк",
                subtitle = "Квантовый бонус +2%",
                category = TransactionCategory.CASHBACK.name,
                amount = 1_450.0,
                incoming = true,
                cardId = quantumCardRef.id
            )

            val tx3 = BankTransaction(
                userId = uid,
                title = "Cloud Core Pro",
                subtitle = "Virtual Pulse ••9041",
                category = TransactionCategory.SUBSCRIPTION.name,
                amount = 2_950.0,
                incoming = false,
                cardId = virtualCardRef.id
            )

            db.batch().apply {
                set(userRef, profile.toCreateMap())
                set(quantumCardRef, quantumCard.toCreateMap())
                set(virtualCardRef, virtualCard.toCreateMap())
                set(tx1Ref, tx1.toCreateMap())
                set(tx2Ref, tx2.toCreateMap())
                set(tx3Ref, tx3.toCreateMap())
            }.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun executeTransfer(
        userId: String,
        profile: UserProfile,
        card: BankCard,
        recipient: String,
        amount: Double,
        category: TransactionCategory
    ): Result<Unit> {
        val path = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(amount > 0.0 && amount <= 1_000_000_000.0) { "Некорректная сумма перевода." }
            require(!card.frozen) { "Карта заморожена. Разморозьте её перед операцией." }
            require(card.balance >= amount) { "Недостаточно средств на выбранной карте." }
            require(recipient.trim().isNotBlank()) { "Укажите получателя." }

            val userRef = db.collection("users").document(uid)
            val cardRef = userRef.collection("cards").document(card.id)
            val txRef = userRef.collection("transactions").document()

            val newCardBalance = (card.balance - amount).coerceAtLeast(0.0)
            val newTotalBalance = (profile.balanceRub - amount).coerceAtLeast(0.0)
            val earnedPoints = (amount * 0.02).toLong().coerceAtLeast(1L)
            val newCashback = (profile.cashbackPoints + earnedPoints).coerceAtMost(10_000_000L)

            val tx = BankTransaction(
                userId = uid,
                title = recipient.trim().take(60),
                subtitle = "${card.title} ••${card.lastFour}",
                category = category.name,
                amount = amount,
                incoming = false,
                cardId = card.id
            )

            db.batch().apply {
                update(
                    userRef,
                    mapOf(
                        "balanceRub" to newTotalBalance,
                        "cashbackPoints" to newCashback,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                update(
                    cardRef,
                    mapOf(
                        "balance" to newCardBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(txRef, tx.toCreateMap())
            }.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun topUpCard(
        userId: String,
        profile: UserProfile,
        card: BankCard,
        amount: Double,
        sourceTitle: String = "Пополнение HyperBank"
    ): Result<Unit> {
        val path = "users/$userId/cards/${card.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(amount > 0.0 && amount <= 10_000_000.0) { "Введите сумму от 1 до 10 000 000 ₽." }

            val userRef = db.collection("users").document(uid)
            val cardRef = userRef.collection("cards").document(card.id)
            val txRef = userRef.collection("transactions").document()

            val newCardBalance = (card.balance + amount).coerceAtMost(1_000_000_000.0)
            val newTotalBalance = (profile.balanceRub + amount).coerceAtMost(1_000_000_000.0)

            val tx = BankTransaction(
                userId = uid,
                title = sourceTitle.take(60),
                subtitle = "${card.title} ••${card.lastFour}",
                category = TransactionCategory.TOPUP.name,
                amount = amount,
                incoming = true,
                cardId = card.id
            )

            db.batch().apply {
                update(
                    userRef,
                    mapOf(
                        "balanceRub" to newTotalBalance,
                        "cashbackPoints" to profile.cashbackPoints,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                update(
                    cardRef,
                    mapOf(
                        "balance" to newCardBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                set(txRef, tx.toCreateMap())
            }.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCardFreeze(userId: String, cardId: String, frozen: Boolean): Result<Unit> {
        val path = "users/$userId/cards/$cardId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(cardId.isNotBlank()) { "Card ID missing." }

            db.collection("users").document(uid).collection("cards").document(cardId)
                .update(
                    mapOf(
                        "frozen" to frozen,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCardLimit(userId: String, cardId: String, newLimit: Double): Result<Unit> {
        val path = "users/$userId/cards/$cardId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(cardId.isNotBlank()) { "Card ID missing." }
            val bounded = newLimit.coerceIn(5_000.0, 5_000_000.0)

            db.collection("users").document(uid).collection("cards").document(cardId)
                .update(
                    mapOf(
                        "spendingLimit" to bounded,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCard(
        userId: String,
        profile: UserProfile,
        title: String,
        tier: CardTier,
        initialDeposit: Double,
        spendingLimit: Double
    ): Result<Unit> {
        val path = "users/$userId/cards"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val cleanTitle = title.trim().take(40).ifBlank { tier.titleRu }
            val safeDeposit = initialDeposit.coerceIn(0.0, 10_000_000.0)
            val safeLimit = spendingLimit.coerceIn(5_000.0, 5_000_000.0)
            val lastFour = Random.nextInt(1000, 9999).toString()
            val prefix = when (tier) {
                CardTier.QUANTUM -> "5536 91"
                CardTier.OBSIDIAN -> "5213 24"
                CardTier.VIRTUAL -> "4276 38"
            }

            val userRef = db.collection("users").document(uid)
            val cardRef = userRef.collection("cards").document()
            val card = BankCard(
                userId = uid,
                title = cleanTitle,
                lastFour = lastFour,
                cardNumberMasked = "$prefix•• •••• $lastFour",
                expiry = "12/30",
                tier = tier.name,
                balance = safeDeposit,
                spendingLimit = safeLimit,
                frozen = false
            )

            db.batch().apply {
                set(cardRef, card.toCreateMap())
                if (safeDeposit > 0.0) {
                    val txRef = userRef.collection("transactions").document()
                    val tx = BankTransaction(
                        userId = uid,
                        title = "Выпуск карты $cleanTitle",
                        subtitle = "Начальный баланс ••$lastFour",
                        category = TransactionCategory.TOPUP.name,
                        amount = safeDeposit,
                        incoming = true,
                        cardId = cardRef.id
                    )
                    set(txRef, tx.toCreateMap())
                    update(
                        userRef,
                        mapOf(
                            "balanceRub" to (profile.balanceRub + safeDeposit).coerceAtMost(1_000_000_000.0),
                            "cashbackPoints" to profile.cashbackPoints,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCard(userId: String, cardId: String): Result<Unit> {
        val path = "users/$userId/cards/$cardId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(cardId.isNotBlank()) { "Card ID missing." }
            db.collection("users").document(uid).collection("cards").document(cardId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredFormation(userId: String, formation: ParticleFormation): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "preferredFormation" to formation.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
