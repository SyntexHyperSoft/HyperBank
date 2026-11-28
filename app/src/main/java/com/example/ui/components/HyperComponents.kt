package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.CurrencyBitcoin
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BankCard
import com.example.data.model.BankTransaction
import com.example.data.model.CardTier
import com.example.data.model.TransactionCategory
import com.example.ui.theme.ActiveNavy
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.DeepRoyalBlue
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
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Locale

private val ruLocale: Locale = Locale.forLanguageTag("ru-RU")

private val rubFormat = DecimalFormat("#,##0.00", DecimalFormatSymbols(ruLocale).apply {
    groupingSeparator = ' '
    decimalSeparator = ','
})

fun formatRub(amount: Double): String = "${rubFormat.format(amount)} ₽"

fun formatTime(tx: BankTransaction): String {
    val ts = tx.createdAt ?: return "Только что"
    val sdf = SimpleDateFormat("dd MMM, HH:mm", ruLocale)
    return sdf.format(ts.toDate())
}

@Composable
fun HyperGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = HairlineBlue.copy(alpha = 0.65f),
    backgroundColor: Color = DeepSapphire.copy(alpha = 0.85f),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        content()
    }
}

@Composable
fun HyperBankCardVisual(
    card: BankCard,
    revealDigits: Boolean,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.0f else 0.97f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardScale"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            card.frozen -> AmberPulse.copy(alpha = 0.7f)
            selected -> QuantumCyan.copy(alpha = 0.85f)
            else -> HairlineBlue.copy(alpha = 0.75f)
        },
        label = "cardBorder"
    )

    val gradientColors = when (card.cardTier) {
        CardTier.QUANTUM -> listOf(Color(0xFF07142B), Color(0xFF0D2857), Color(0xFF050B18))
        CardTier.OBSIDIAN -> listOf(Color(0xFF040710), Color(0xFF0C1A36), Color(0xFF02050C))
        CardTier.VIRTUAL -> listOf(Color(0xFF081D3A), Color(0xFF103770), Color(0xFF061024))
    }

    val panDisplay = if (revealDigits) {
        when (card.cardTier) {
            CardTier.QUANTUM -> "5536 9140 8821 ${card.lastFour}"
            CardTier.OBSIDIAN -> "5213 2490 1173 ${card.lastFour}"
            CardTier.VIRTUAL -> "4276 3802 6419 ${card.lastFour}"
        }
    } else {
        card.cardNumberMasked
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradientColors))
            .border(1.5.dp, borderColor, RoundedCornerShape(24.dp))
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = StarlightWhite,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (card.frozen) "ЗАМОРОЖЕНА" else card.cardTier.titleRu.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (card.frozen) AmberPulse else QuantumCyan
                    )
                }

                Icon(
                    imageVector = if (card.frozen) Icons.Rounded.AcUnit else Icons.Rounded.Contactless,
                    contentDescription = if (card.frozen) "Карта заморожена" else "Бесконтактная оплата",
                    tint = if (card.frozen) AmberPulse else ElectricBlue,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = formatRub(card.balance),
                style = MaterialTheme.typography.headlineLarge,
                color = StarlightWhite,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = panDisplay,
                    style = MaterialTheme.typography.labelMedium,
                    color = CoolSlate
                )
                Text(
                    text = if (revealDigits) "${card.expiry} • CVV 742" else card.expiry,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue
                )
            }
        }
    }
}

@Composable
fun TransactionRow(
    tx: BankTransaction,
    modifier: Modifier = Modifier
) {
    val icon = when (tx.transactionCategory) {
        TransactionCategory.TRANSFER -> Icons.AutoMirrored.Rounded.Send
        TransactionCategory.TOPUP -> Icons.Rounded.SouthWest
        TransactionCategory.SUBSCRIPTION -> Icons.Rounded.Subscriptions
        TransactionCategory.CASHBACK -> Icons.Rounded.AutoAwesome
        TransactionCategory.SHOPPING -> Icons.Rounded.ShoppingBag
        TransactionCategory.CRYPTO -> Icons.Rounded.CurrencyBitcoin
    }

    val accent = if (tx.incoming) EmeraldPulse else ElectricBlue

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MidnightAbyss.copy(alpha = 0.72f))
            .border(1.dp, HairlineBlue.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.25f), ElevatedNavy)
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = tx.transactionCategory.titleRu,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.title,
                style = MaterialTheme.typography.titleMedium,
                color = StarlightWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${tx.subtitle} • ${formatTime(tx)}",
                style = MaterialTheme.typography.bodyMedium,
                color = CoolSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = (if (tx.incoming) "+" else "−") + formatRub(tx.amount),
            style = MaterialTheme.typography.titleMedium,
            color = if (tx.incoming) EmeraldPulse else StarlightWhite,
            fontWeight = FontWeight.SemiBold
        )
    }
}
