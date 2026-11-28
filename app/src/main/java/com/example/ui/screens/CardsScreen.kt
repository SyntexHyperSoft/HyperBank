package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BankCard
import com.example.data.model.CardTier
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.HyperBankCardVisual
import com.example.ui.components.HyperGlassCard
import com.example.ui.components.formatRub
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonPulse
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.HairlineBlue
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.StarlightWhite

@Composable
fun CardsScreen(
    profileState: UiState<UserProfile?>,
    cardsState: UiState<List<BankCard>>,
    onToggleFreeze: (BankCard) -> Unit,
    onUpdateLimit: (BankCard, Double) -> Unit,
    onCreateCard: (UserProfile, String, CardTier, Double, Double) -> Unit,
    onDeleteCard: (BankCard) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val cards = (cardsState as? UiState.Success)?.data.orEmpty()

    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var revealDigits by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val selectedCard = cards.firstOrNull { it.id == selectedCardId } ?: cards.firstOrNull()
    var sliderLimit by remember(selectedCard?.id, selectedCard?.spendingLimit) {
        mutableFloatStateOf((selectedCard?.spendingLimit ?: 150_000.0).toFloat())
    }

    LaunchedEffect(cards) {
        if (selectedCardId == null && cards.isNotEmpty()) {
            selectedCardId = cards.first().id
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Карты и Сейфы",
                            style = MaterialTheme.typography.headlineMedium,
                            color = StarlightWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Управление картами HyperBank",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolSlate
                        )
                    }

                    Button(
                        onClick = { showCreateDialog = true },
                        enabled = profile != null,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HyperCobalt),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("issue_new_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCard,
                            contentDescription = "Выпустить карту",
                            tint = StarlightWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Выпустить", color = StarlightWhite)
                    }
                }
            }

            when (cardsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = QuantumCyan)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        HyperGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = cardsState.message,
                                color = CrimsonPulse,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    items(cards, key = { it.id }) { card ->
                        val isSelected = card.id == selectedCard?.id
                        HyperBankCardVisual(
                            card = card,
                            revealDigits = revealDigits && isSelected,
                            selected = isSelected,
                            onClick = { selectedCardId = card.id },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_item_${card.lastFour}")
                        )
                    }
                }
            }

            if (selectedCard != null) {
                item {
                    HyperGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = QuantumCyan.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Настройки: ${selectedCard.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StarlightWhite
                                )
                                IconButton(
                                    onClick = { revealDigits = !revealDigits },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("toggle_reveal_card_btn")
                                ) {
                                    Icon(
                                        imageVector = if (revealDigits) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Показать реквизиты",
                                        tint = QuantumCyan
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.AcUnit,
                                        contentDescription = null,
                                        tint = if (selectedCard.frozen) AmberPulse else ElectricBlue
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Заморозить карту",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = StarlightWhite
                                        )
                                        Text(
                                            text = if (selectedCard.frozen) "Операции временно заблокированы" else "Карта активна",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CoolSlate
                                        )
                                    }
                                }

                                Switch(
                                    checked = selectedCard.frozen,
                                    onCheckedChange = { onToggleFreeze(selectedCard) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianVoid,
                                        checkedTrackColor = AmberPulse,
                                        uncheckedThumbColor = StarlightWhite,
                                        uncheckedTrackColor = ElevatedNavy
                                    ),
                                    modifier = Modifier.testTag("freeze_card_switch")
                                )
                            }

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Месячный лимит",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = CoolSlate
                                    )
                                    Text(
                                        text = formatRub(sliderLimit.toDouble()),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = QuantumCyan
                                    )
                                }

                                Slider(
                                    value = sliderLimit,
                                    onValueChange = { sliderLimit = it },
                                    valueRange = 10_000f..1_000_000f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = QuantumCyan,
                                        activeTrackColor = HyperCobalt,
                                        inactiveTrackColor = ElevatedNavy
                                    )
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (cards.size > 1) {
                                        OutlinedButton(
                                            onClick = { onDeleteCard(selectedCard) },
                                            border = BorderStroke(1.dp, CrimsonPulse.copy(alpha = 0.5f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonPulse)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Закрыть")
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.width(1.dp))
                                    }

                                    Button(
                                        onClick = { onUpdateLimit(selectedCard, sliderLimit.toDouble()) },
                                        colors = ButtonDefaults.buttonColors(containerColor = HyperCobalt)
                                    ) {
                                        Text("Сохранить лимит", color = StarlightWhite)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && profile != null) {
        CreateCardDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, tier, deposit, limit ->
                onCreateCard(profile, title, tier, deposit, limit)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateCardDialog(
    onDismiss: () -> Unit,
    onCreate: (String, CardTier, Double, Double) -> Unit
) {
    var title by remember { mutableStateOf("Hyper Cyber") }
    var selectedTier by remember { mutableStateOf(CardTier.QUANTUM) }
    var depositText by remember { mutableStateOf("25000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSapphire,
        titleContentColor = StarlightWhite,
        textContentColor = CoolSlate,
        title = { Text("Выпуск новой карты") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(40) },
                    label = { Text("Название карты") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Тариф / дизайн", style = MaterialTheme.typography.labelLarge, color = StarlightWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CardTier.entries.forEach { tier ->
                        val active = tier == selectedTier
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTier = tier },
                            color = if (active) HyperCobalt else ElevatedNavy,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (active) QuantumCyan else HairlineBlue
                            )
                        ) {
                            Text(
                                text = tier.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = StarlightWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = depositText,
                    onValueChange = { input -> depositText = input.filter { it.isDigit() } },
                    label = { Text("Стартовый баланс (₽)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val deposit = depositText.toDoubleOrNull() ?: 0.0
                    onCreate(title, selectedTier, deposit, 250_000.0)
                },
                colors = ButtonDefaults.buttonColors(containerColor = HyperCobalt)
            ) {
                Text("Создать карту", color = StarlightWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = CoolSlate)
            }
        }
    )
}
