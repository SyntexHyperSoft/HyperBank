package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ParticleFxSettings
import com.example.data.model.BankCard
import com.example.data.model.BankTransaction
import com.example.data.model.ParticleFormation
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.HyperBankCardVisual
import com.example.ui.components.HyperGlassCard
import com.example.ui.components.TransactionRow
import com.example.ui.components.formatRub
import com.example.ui.particles.HyperParticleCanvas
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.HairlineBlue
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.QuantumCyan
import com.example.ui.theme.StarlightWhite

@Composable
fun HomeScreen(
    profileState: UiState<UserProfile?>,
    cardsState: UiState<List<BankCard>>,
    transactionsState: UiState<List<BankTransaction>>,
    fxSettings: ParticleFxSettings,
    burstTrigger: Int,
    onCycleFormation: (ParticleFormation) -> Unit,
    onNavigateToTransfers: () -> Unit,
    onNavigateToCards: () -> Unit,
    onNavigateToParticleLab: () -> Unit,
    onQuickTopUp: (UserProfile, BankCard, Double) -> Unit,
    onSignOut: () -> Unit
) {
    var showTopUpDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data
    val cards = (cardsState as? UiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val activeFormation = profile?.formation ?: ParticleFormation.JARVIS_ORB

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(HyperCobalt, QuantumCyan))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (profile?.displayName?.firstOrNull() ?: 'H').uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = ObsidianVoid,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "HyperBank",
                                style = MaterialTheme.typography.labelSmall,
                                color = QuantumCyan
                            )
                            Text(
                                text = profile?.displayName ?: "Загрузка профиля...",
                                style = MaterialTheme.typography.titleLarge,
                                color = StarlightWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DeepSapphire)
                            .border(1.dp, HairlineBlue.copy(alpha = 0.6f), CircleShape)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Выйти из аккаунта",
                            tint = ElectricBlue
                        )
                    }
                }
            }

            // Interactive 3D Particle Balance Hero
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = MidnightAbyss,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(QuantumCyan.copy(alpha = 0.5f), HairlineBlue.copy(alpha = 0.4f))
                        )
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HyperParticleCanvas(
                            formation = activeFormation,
                            settings = fxSettings,
                            burstTrigger = burstTrigger,
                            interactive = true,
                            centerYBias = 0.52f,
                            scaleMultiplier = 1.05f,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Subtle dark scrim for crisp readability over glowing particles
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ObsidianVoid.copy(alpha = 0.45f),
                                            Color.Transparent,
                                            ObsidianVoid.copy(alpha = 0.72f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ОБЩИЙ БАЛАНС",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CoolSlate
                                )

                                // Tap to morph 3D particle formation
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            val all = ParticleFormation.entries
                                            val next = all[(all.indexOf(activeFormation) + 1) % all.size]
                                            onCycleFormation(next)
                                        }
                                        .testTag("cycle_formation_pill"),
                                    color = DeepSapphire.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, QuantumCyan.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = "Сменить 3D эффект",
                                            tint = QuantumCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = activeFormation.subtitleEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = QuantumCyan
                                        )
                                    }
                                }
                            }

                            Column {
                                when (profileState) {
                                    is UiState.Loading -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            color = QuantumCyan,
                                            strokeWidth = 2.5.dp
                                        )
                                    }
                                    is UiState.Error -> {
                                        Text(
                                            text = profileState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    is UiState.Success -> {
                                        Text(
                                            text = formatRub(profile?.balanceRub ?: 0.0),
                                            style = MaterialTheme.typography.displayLarge,
                                            color = StarlightWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Surface(
                                                color = EmeraldPulse.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = "+${profile?.cashbackPoints ?: 0} HyperPoints",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = EmeraldPulse,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Text(
                                                text = "Потяните сферу • FX",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = ElectricBlue
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        label = "Перевод",
                        onClick = onNavigateToTransfers,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_transfer_btn")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Add,
                        label = "Пополнить",
                        onClick = { showTopUpDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_topup_btn")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.CreditCard,
                        label = "Карты",
                        onClick = onNavigateToCards,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_cards_btn")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Hub,
                        label = "FX Ядро",
                        onClick = onNavigateToParticleLab,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_fx_btn")
                    )
                }
            }

            // Cards Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Мои карты",
                        style = MaterialTheme.typography.titleLarge,
                        color = StarlightWhite
                    )
                    TextButton(onClick = onNavigateToCards) {
                        Text("Все карты", color = QuantumCyan)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                when (cardsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = QuantumCyan)
                        }
                    }
                    is UiState.Error -> {
                        HyperGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = cardsState.message,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (cards.isEmpty()) {
                            HyperGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = QuantumCyan)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Выпустите вашу первую карту Hyper Quantum во вкладке «Карты».",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CoolSlate
                                    )
                                }
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(cards, key = { it.id }) { card ->
                                    HyperBankCardVisual(
                                        card = card,
                                        revealDigits = false,
                                        selected = true,
                                        onClick = onNavigateToCards,
                                        modifier = Modifier.width(286.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Recent Transactions
            item {
                Text(
                    text = "Последние операции",
                    style = MaterialTheme.typography.titleLarge,
                    color = StarlightWhite
                )
            }

            when (transactionsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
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
                                text = transactionsState.message,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (transactions.isEmpty()) {
                        item {
                            HyperGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ElectricBlue)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "История операций пуста. Пополните счёт или сделайте перевод.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CoolSlate
                                    )
                                }
                            }
                        }
                    } else {
                        items(transactions.take(12), key = { it.id }) { tx ->
                            TransactionRow(tx = tx)
                        }
                    }
                }
            }
        }
    }

    if (showTopUpDialog && profile != null && cards.isNotEmpty()) {
        QuickTopUpDialog(
            cards = cards,
            onDismiss = { showTopUpDialog = false },
            onConfirm = { card, amount ->
                onQuickTopUp(profile, card, amount)
                showTopUpDialog = false
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(78.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = DeepSapphire.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, HairlineBlue.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = QuantumCyan,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = StarlightWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickTopUpDialog(
    cards: List<BankCard>,
    onDismiss: () -> Unit,
    onConfirm: (BankCard, Double) -> Unit
) {
    var selectedCard by remember { mutableStateOf(cards.first()) }
    var amountText by remember { mutableStateOf("10000") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepSapphire,
        titleContentColor = StarlightWhite,
        textContentColor = CoolSlate,
        title = { Text("Мгновенное пополнение") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Карта зачисления: ${selectedCard.title} ••${selectedCard.lastFour}")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cards.take(3).forEach { c ->
                        val active = c.id == selectedCard.id
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCard = c },
                            color = if (active) HyperCobalt else ElevatedNavy,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "••${c.lastFour}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StarlightWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input.filter { it.isDigit() || it == '.' }
                    },
                    label = { Text("Сумма (₽)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (amount > 0.0) onConfirm(selectedCard, amount)
                },
                colors = ButtonDefaults.buttonColors(containerColor = HyperCobalt)
            ) {
                Text("Пополнить", color = StarlightWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена", color = CoolSlate)
            }
        }
    )
}
