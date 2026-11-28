package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.model.TransactionCategory
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.HyperGlassCard
import com.example.ui.components.formatRub
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.HairlineBlue
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.StarlightWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransfersScreen(
    profileState: UiState<UserProfile?>,
    cardsState: UiState<List<BankCard>>,
    isBusy: Boolean,
    onExecuteTransfer: (UserProfile, BankCard, String, Double, TransactionCategory) -> Unit,
    onTopUp: (UserProfile, BankCard, Double, String) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val cards = (cardsState as? UiState.Success)?.data.orEmpty()

    var isTopUpMode by remember { mutableStateOf(false) }
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var recipient by remember { mutableStateOf("Перевод по СБП") }
    var amountText by remember { mutableStateOf("2500") }
    var selectedCategory by remember { mutableStateOf(TransactionCategory.TRANSFER) }

    val selectedCard = cards.firstOrNull { it.id == selectedCardId } ?: cards.firstOrNull()
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0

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
                Column {
                    Text(
                        text = "Переводы и Платежи",
                        style = MaterialTheme.typography.headlineMedium,
                        color = StarlightWhite,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Мгновенное исполнение с квантовым кэшбэком 2%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoolSlate
                    )
                }
            }

            // Mode Switcher
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(DeepSapphire)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModePill(
                        label = "Отправить",
                        selected = !isTopUpMode,
                        onClick = { isTopUpMode = false },
                        modifier = Modifier.weight(1f)
                    )
                    ModePill(
                        label = "Пополнить",
                        selected = isTopUpMode,
                        onClick = { isTopUpMode = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Card Selector
            item {
                HyperGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (isTopUpMode) "Карта зачисления" else "Карта списания",
                            style = MaterialTheme.typography.labelLarge,
                            color = CoolSlate
                        )

                        if (cards.isEmpty()) {
                            Text(
                                text = "Сначала выпустите карту во вкладке «Карты».",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmberPulse
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                cards.forEach { card ->
                                    val active = card.id == selectedCard?.id
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedCardId = card.id },
                                        color = if (active) HyperCobalt.copy(alpha = 0.35f) else ElevatedNavy,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) QuantumCyan else HairlineBlue
                                        )
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                            Text(
                                                text = "${card.title} ••${card.lastFour}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = StarlightWhite
                                            )
                                            Text(
                                                text = if (card.frozen) "Заморожена" else formatRub(card.balance),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (card.frozen) AmberPulse else QuantumCyan
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recipient & Amount
            item {
                HyperGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!isTopUpMode) {
                            OutlinedTextField(
                                value = recipient,
                                onValueChange = { recipient = it.take(60) },
                                label = { Text("Получатель или сервис") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("transfer_recipient_input")
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Перевод по СБП", "Алексей К.", "Cloud Hosting", "HyperCrypto").forEach { preset ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { recipient = preset },
                                        color = ElevatedNavy,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, HairlineBlue.copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = preset,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricBlue,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Категория",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoolSlate
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    TransactionCategory.TRANSFER,
                                    TransactionCategory.SHOPPING,
                                    TransactionCategory.SUBSCRIPTION,
                                    TransactionCategory.CRYPTO
                                ).forEach { cat ->
                                    val active = cat == selectedCategory
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedCategory = cat },
                                        color = if (active) HyperCobalt else ElevatedNavy,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = cat.titleRu,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StarlightWhite,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { input ->
                                amountText = input.filter { it.isDigit() || it == '.' }
                            },
                            label = { Text("Сумма операции (₽)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("transfer_amount_input")
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("1000", "5000", "15000", "50000").forEach { presetAmt ->
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { amountText = presetAmt },
                                    color = ElevatedNavy,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, HairlineBlue.copy(alpha = 0.5f))
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${presetAmt} ₽",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QuantumCyan
                                        )
                                    }
                                }
                            }
                        }

                        if (!isTopUpMode && parsedAmount > 0.0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Начислится +${(parsedAmount * 0.02).toLong().coerceAtLeast(1L)} HyperPoints",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EmeraldPulse
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val p = profile ?: return@Button
                                val c = selectedCard ?: return@Button
                                if (parsedAmount <= 0.0) return@Button
                                if (isTopUpMode) {
                                    onTopUp(p, c, parsedAmount, "Пополнение HyperVault")
                                } else {
                                    onExecuteTransfer(p, c, recipient, parsedAmount, selectedCategory)
                                }
                            },
                            enabled = !isBusy && profile != null && selectedCard != null && parsedAmount > 0.0 && (isTopUpMode || !selectedCard.frozen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("execute_transfer_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HyperCobalt,
                                contentColor = StarlightWhite
                            )
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = QuantumCyan,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (isTopUpMode) Icons.Rounded.Add else Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isTopUpMode) "Пополнить на ${formatRub(parsedAmount)}" else "Перевести ${formatRub(parsedAmount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = if (selected) HyperCobalt else ObsidianVoid.copy(alpha = 0.4f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = StarlightWhite,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}
