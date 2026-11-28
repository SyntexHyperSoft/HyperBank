package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HyperBankRepository
import com.example.data.ParticleFxSettings
import com.example.data.ServerBridgePreferences
import com.example.data.ServerPingResult
import com.example.data.model.BankCard
import com.example.data.model.BankTransaction
import com.example.data.model.CardTier
import com.example.data.model.ParticleFormation
import com.example.data.model.TransactionCategory
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HyperBankViewModel(
    private val repository: HyperBankRepository,
    private val preferences: ServerBridgePreferences,
    private val currentUserId: String
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing profile", root)
                emit(UiState.Error(root.message ?: "Не удалось загрузить профиль"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val cardsState: StateFlow<UiState<List<BankCard>>> =
        repository.observeCards(currentUserId)
            .map<List<BankCard>, UiState<List<BankCard>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing cards", root)
                emit(UiState.Error(root.message ?: "Не удалось загрузить карты"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val transactionsState: StateFlow<UiState<List<BankTransaction>>> =
        repository.observeTransactions(currentUserId)
            .map<List<BankTransaction>, UiState<List<BankTransaction>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing transactions", root)
                emit(UiState.Error(root.message ?: "Не удалось загрузить историю"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val fxSettings: StateFlow<ParticleFxSettings> =
        preferences.fxSettings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ParticleFxSettings()
        )

    val legacyServerUrl: StateFlow<String> =
        preferences.legacyServerUrl.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ""
        )

    private val _burstTrigger = MutableStateFlow(0)
    val burstTrigger: StateFlow<Int> = _burstTrigger.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _serverPingResult = MutableStateFlow<ServerPingResult?>(null)
    val serverPingResult: StateFlow<ServerPingResult?> = _serverPingResult.asStateFlow()

    private val _isPingingServer = MutableStateFlow(false)
    val isPingingServer: StateFlow<Boolean> = _isPingingServer.asStateFlow()

    init {
        viewModelScope.launch {
            val authUser = Firebase.auth.currentUser
            repository.ensureUserProvisioned(
                userId = currentUserId,
                displayName = authUser?.displayName ?: "Hyper Client",
                email = authUser?.email ?: ""
            )
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun triggerParticleBurst() {
        _burstTrigger.value = _burstTrigger.value + 1
    }

    fun selectFormation(formation: ParticleFormation) {
        triggerParticleBurst()
        viewModelScope.launch {
            val result = repository.updatePreferredFormation(currentUserId, formation)
            result.onFailure { e ->
                _actionMessage.value = e.localizedMessage ?: "Не удалось сохранить формацию"
            }
        }
    }

    fun updateFxSettings(settings: ParticleFxSettings) {
        viewModelScope.launch {
            preferences.saveFxSettings(settings)
        }
    }

    fun executeTransfer(
        profile: UserProfile,
        card: BankCard,
        recipient: String,
        amount: Double,
        category: TransactionCategory
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.executeTransfer(
                userId = currentUserId,
                profile = profile,
                card = card,
                recipient = recipient,
                amount = amount,
                category = category
            )
            _isBusy.value = false
            result.onSuccess {
                triggerParticleBurst()
                _actionMessage.value = "Перевод выполнен успешно"
            }.onFailure { e ->
                _actionMessage.value = e.localizedMessage ?: "Ошибка перевода"
            }
        }
    }

    fun topUpCard(
        profile: UserProfile,
        card: BankCard,
        amount: Double,
        sourceTitle: String = "Мгновенное пополнение"
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.topUpCard(
                userId = currentUserId,
                profile = profile,
                card = card,
                amount = amount,
                sourceTitle = sourceTitle
            )
            _isBusy.value = false
            result.onSuccess {
                triggerParticleBurst()
                _actionMessage.value = "Баланс пополнен"
            }.onFailure { e ->
                _actionMessage.value = e.localizedMessage ?: "Ошибка пополнения"
            }
        }
    }

    fun toggleCardFreeze(card: BankCard) {
        viewModelScope.launch {
            val targetState = !card.frozen
            val result = repository.toggleCardFreeze(currentUserId, card.id, targetState)
            result.onSuccess {
                triggerParticleBurst()
                _actionMessage.value = if (targetState) "Карта заморожена" else "Карта разморожена"
            }.onFailure { e ->
                _actionMessage.value = e.localizedMessage ?: "Не удалось обновить статус карты"
            }
        }
    }

    fun updateCardLimit(card: BankCard, limit: Double) {
        viewModelScope.launch {
            val result = repository.updateCardLimit(currentUserId, card.id, limit)
            result.onSuccess {
                _actionMessage.value = "Лимит обновлён"
            }.onFailure { e ->
                _actionMessage.value = e.localizedMessage ?: "Ошибка обновления лимита"
            }
        }
    }

    fun createCard(
        profile: UserProfile,
        title: String,
        tier: CardTier,
        initialDeposit: Double,
        spendingLimit: Double
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createCard(
                userId = currentUserId,
                profile = profile,
                title = title,
                tier = tier,
                initialDeposit = initialDeposit,
                spendingLimit = spendingLimit
            )
            _isBusy.value = false
            result.onSuccess {
                triggerParticleBurst()
                _actionMessage.value = "Новая карта HyperBank выпущена"
            }.onFailure { e ->
                _actionMessage.value = e.localizedMessage ?: "Не удалось выпустить карту"
            }
        }
    }

    fun deleteCard(card: BankCard) {
        viewModelScope.launch {
            val result = repository.deleteCard(currentUserId, card.id)
            result.onSuccess {
                _actionMessage.value = "Карта закрыта"
            }.onFailure { e ->
                _actionMessage.value = e.localizedMessage ?: "Ошибка закрытия карты"
            }
        }
    }

    fun saveAndPingLegacyServer(url: String) {
        viewModelScope.launch {
            val trimmed = url.trim()
            preferences.saveLegacyServerUrl(trimmed)
            if (trimmed.isBlank()) {
                _serverPingResult.value = null
                return@launch
            }
            _isPingingServer.value = true
            _serverPingResult.value = preferences.pingServer(trimmed)
            _isPingingServer.value = false
        }
    }

    private companion object {
        const val TAG = "HyperBankVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
