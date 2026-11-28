package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ParticleFxSettings
import com.example.data.ServerPingResult
import com.example.data.model.ParticleFormation
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.HyperGlassCard
import com.example.ui.particles.HyperParticleCanvas
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.CoolSlate
import com.example.ui.theme.CrimsonPulse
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
import kotlin.math.roundToInt

@Composable
fun ParticleLabScreen(
    profileState: UiState<UserProfile?>,
    fxSettings: ParticleFxSettings,
    burstTrigger: Int,
    legacyServerUrl: String,
    pingResult: ServerPingResult?,
    isPinging: Boolean,
    onSelectFormation: (ParticleFormation) -> Unit,
    onUpdateFxSettings: (ParticleFxSettings) -> Unit,
    onTriggerBurst: () -> Unit,
    onSaveAndPingServer: (String) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val activeFormation = profile?.formation ?: ParticleFormation.JARVIS_ORB
    val formations = ParticleFormation.entries
    val currentIndex = formations.indexOf(activeFormation).coerceAtLeast(0)

    var serverUrlDraft by remember(legacyServerUrl) { mutableStateOf(legacyServerUrl) }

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
                            text = "FX Ядро • Частицы",
                            style = MaterialTheme.typography.headlineMedium,
                            color = StarlightWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Интерактивный 3D-симулятор & Сервер",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolSlate
                        )
                    }

                    IconButton(
                        onClick = onTriggerBurst,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(HyperCobalt.copy(alpha = 0.35f))
                            .border(1.dp, QuantumCyan.copy(alpha = 0.6f), CircleShape)
                            .testTag("particle_burst_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Импульс частиц",
                            tint = QuantumCyan
                        )
                    }
                }
            }

            // Interactive 3D Particle Viewport (particles.casberry.in style)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = ObsidianVoid,
                    border = BorderStroke(
                        1.dp,
                        Brush.linearGradient(
                            listOf(QuantumCyan.copy(alpha = 0.55f), HairlineBlue)
                        )
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HyperParticleCanvas(
                            formation = activeFormation,
                            settings = fxSettings,
                            burstTrigger = burstTrigger,
                            interactive = true,
                            centerYBias = 0.46f,
                            scaleMultiplier = 1.08f,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Top Telemetry HUD
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = DeepSapphire.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HairlineBlue.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "${(720 * fxSettings.density).roundToInt()} UNITS • 60 FPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = QuantumCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                color = DeepSapphire.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, HairlineBlue.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "Свайп = 3D • Тап = Импульс",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Bottom Formation Switcher Bar (matching video carousel)
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MidnightAbyss.copy(alpha = 0.88f))
                                .border(1.dp, QuantumCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    val prev = formations[(currentIndex - 1 + formations.size) % formations.size]
                                    onSelectFormation(prev)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("prev_formation_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = "Предыдущая формация",
                                    tint = QuantumCyan
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = activeFormation.subtitleEn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StarlightWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = activeFormation.titleRu,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricBlue
                                )
                            }

                            IconButton(
                                onClick = {
                                    val next = formations[(currentIndex + 1) % formations.size]
                                    onSelectFormation(next)
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("next_formation_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Следующая формация",
                                    tint = QuantumCyan
                                )
                            }
                        }
                    }
                }
            }

            // Physics & Visual Style Controls
            item {
                HyperGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "СИМУЛЯЦИЯ ЧАСТИЦ",
                                style = MaterialTheme.typography.labelMedium,
                                color = QuantumCyan
                            )
                            OutlinedButton(
                                onClick = { onUpdateFxSettings(ParticleFxSettings()) },
                                border = BorderStroke(1.dp, HairlineBlue),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Сброс", style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                            }
                        }

                        FxSlider(
                            label = "Плотность точек",
                            valueText = "${(fxSettings.density * 100).roundToInt()}%",
                            value = fxSettings.density,
                            range = 0.25f..1.0f,
                            onValueChange = { onUpdateFxSettings(fxSettings.copy(density = it)) }
                        )

                        FxSlider(
                            label = "Скорость вращения",
                            valueText = "${String.format("%.1f", fxSettings.speed)}x",
                            value = fxSettings.speed,
                            range = 0.2f..2.5f,
                            onValueChange = { onUpdateFxSettings(fxSettings.copy(speed = it)) }
                        )

                        FxSlider(
                            label = "Свечение (Glow)",
                            valueText = "${(fxSettings.glowIntensity * 100).roundToInt()}%",
                            value = fxSettings.glowIntensity,
                            range = 0.3f..1.5f,
                            onValueChange = { onUpdateFxSettings(fxSettings.copy(glowIntensity = it)) }
                        )

                        FxSlider(
                            label = "Пульсация ядра",
                            valueText = "${(fxSettings.pulseStrength * 100).roundToInt()}%",
                            value = fxSettings.pulseStrength,
                            range = 0.0f..1.5f,
                            onValueChange = { onUpdateFxSettings(fxSettings.copy(pulseStrength = it)) }
                        )
                    }
                }
            }

            // Database & Legacy Server Bridge Section
            item {
                HyperGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = EmeraldPulse)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Облачная база HyperBank (Firestore)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StarlightWhite
                                )
                                Text(
                                    text = "Синхронизация активна • DB: ${stringResource(R.string.firestore_database_id).takeLast(12)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPulse
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Dns, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Внешний сервер (Legacy Bank API)",
                                style = MaterialTheme.typography.titleMedium,
                                color = StarlightWhite
                            )
                        }

                        Text(
                            text = "Если у вашего прошлого банка был собственный REST-сервер, укажите его URL для проверки и синхронизации.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CoolSlate
                        )

                        OutlinedTextField(
                            value = serverUrlDraft,
                            onValueChange = { serverUrlDraft = it },
                            label = { Text("URL сервера (например, https://api.mybank.ru/health)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("legacy_server_url_input")
                        )

                        if (pingResult != null) {
                            Surface(
                                color = (if (pingResult.reachable) EmeraldPulse else AmberPulse).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    (if (pingResult.reachable) EmeraldPulse else CrimsonPulse).copy(alpha = 0.45f)
                                )
                            ) {
                                Text(
                                    text = pingResult.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = StarlightWhite,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { onSaveAndPingServer(serverUrlDraft) },
                            enabled = !isPinging,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("ping_server_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HyperCobalt)
                        ) {
                            if (isPinging) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = QuantumCyan,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Сохранить и проверить сервер", color = StarlightWhite)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FxSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = CoolSlate)
            Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = QuantumCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = QuantumCyan,
                activeTrackColor = HyperCobalt,
                inactiveTrackColor = ElevatedNavy
            )
        )
    }
}
