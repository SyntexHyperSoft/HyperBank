package com.example.ui.particles

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.ParticleFxSettings
import com.example.data.model.ParticleFormation
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.HyperCobalt
import com.example.ui.theme.NeonAzure
import com.example.ui.theme.QuantumCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val MAX_PARTICLES = 720

private class ParticleBuffers(val count: Int = MAX_PARTICLES) {
    val curX = FloatArray(count)
    val curY = FloatArray(count)
    val curZ = FloatArray(count)
    val targetX = FloatArray(count)
    val targetY = FloatArray(count)
    val targetZ = FloatArray(count)
    val phase = FloatArray(count)
    val colorMix = FloatArray(count)
    val pointSize = FloatArray(count)
    val role = IntArray(count) // 0 = core/body, 1 = orbital ring / accent stream

    // Reusable per-frame projection buffers (zero GC allocations)
    val projX = FloatArray(count)
    val projY = FloatArray(count)
    val projZ = FloatArray(count)
    val projScale = FloatArray(count)

    init {
        val rng = Random(4207)
        for (i in 0 until count) {
            phase[i] = rng.nextFloat() * (2f * PI.toFloat())
            colorMix[i] = rng.nextFloat()
            pointSize[i] = 1.4f + rng.nextFloat() * 2.4f
            curX[i] = (rng.nextFloat() - 0.5f) * 2.2f
            curY[i] = (rng.nextFloat() - 0.5f) * 2.2f
            curZ[i] = (rng.nextFloat() - 0.5f) * 2.2f
        }
    }
}

private fun populateTargets(buffers: ParticleBuffers, formation: ParticleFormation) {
    val n = buffers.count
    val goldenAngle = PI.toFloat() * (3f - sqrt(5f))

    when (formation) {
        ParticleFormation.JARVIS_ORB -> {
            val coreCount = (n * 0.55f).toInt()
            for (i in 0 until n) {
                if (i < coreCount) {
                    val t = (i + 0.5f) / coreCount
                    val y = 1f - 2f * t
                    val r = sqrt((1f - y * y).coerceAtLeast(0f))
                    val theta = goldenAngle * i
                    val rad = 0.52f
                    buffers.targetX[i] = cos(theta) * r * rad
                    buffers.targetY[i] = y * rad
                    buffers.targetZ[i] = sin(theta) * r * rad
                    buffers.role[i] = 0
                } else {
                    val ringIdx = (i - coreCount) % 3
                    val angle = ((i - coreCount).toFloat() / (n - coreCount)) * 2f * PI.toFloat() * 4f
                    val ringRadius = when (ringIdx) {
                        0 -> 0.82f
                        1 -> 0.96f
                        else -> 1.08f
                    }
                    val rx = cos(angle) * ringRadius
                    val rz = sin(angle) * ringRadius
                    val tilt = when (ringIdx) {
                        0 -> 0.42f
                        1 -> -0.68f
                        else -> 1.12f
                    }
                    val cosT = cos(tilt)
                    val sinT = sin(tilt)
                    buffers.targetX[i] = rx
                    buffers.targetY[i] = -rz * sinT
                    buffers.targetZ[i] = rz * cosT
                    buffers.role[i] = 1
                }
            }
        }

        ParticleFormation.SPHERE -> {
            for (i in 0 until n) {
                val t = (i + 0.5f) / n
                val phi = acos(1f - 2f * t)
                val theta = goldenAngle * i
                val rad = 0.88f
                buffers.targetX[i] = rad * sin(phi) * cos(theta)
                buffers.targetY[i] = rad * cos(phi)
                buffers.targetZ[i] = rad * sin(phi) * sin(theta)
                buffers.role[i] = if (i % 7 == 0) 1 else 0
            }
        }

        ParticleFormation.CUBE -> {
            // 9x9x9 lattice ~ 729 points + edge highlights
            val side = 9
            for (i in 0 until n) {
                val ix = i % side
                val iy = (i / side) % side
                val iz = (i / (side * side)) % side
                val step = 1.48f / (side - 1)
                val x = -0.74f + ix * step
                val y = -0.74f + iy * step
                val z = -0.74f + iz * step
                buffers.targetX[i] = x
                buffers.targetY[i] = y
                buffers.targetZ[i] = z
                val onEdge = (ix == 0 || ix == side - 1) && (iy == 0 || iy == side - 1) ||
                    (ix == 0 || ix == side - 1) && (iz == 0 || iz == side - 1) ||
                    (iy == 0 || iy == side - 1) && (iz == 0 || iz == side - 1)
                buffers.role[i] = if (onEdge) 1 else 0
            }
        }

        ParticleFormation.VORTEX -> {
            for (i in 0 until n) {
                val progress = i.toFloat() / n
                val height = -0.95f + progress * 1.9f
                val radius = 0.16f + (progress * progress) * 0.92f
                val angle = progress * 22f * PI.toFloat() + (i % 5) * (2f * PI.toFloat() / 5f)
                buffers.targetX[i] = cos(angle) * radius
                buffers.targetY[i] = height
                buffers.targetZ[i] = sin(angle) * radius
                buffers.role[i] = if (progress > 0.65f) 1 else 0
            }
        }

        ParticleFormation.GALACTIC -> {
            for (i in 0 until n) {
                val stream = i % 2
                val t = (i / 2).toFloat() / (n / 2)
                val y = -0.98f + t * 1.96f
                val wave = sin(t * 7f + stream * PI.toFloat()) * 0.42f
                val spread = ((i * 37 % 100) / 100f - 0.5f) * 0.34f
                val xOffset = if (stream == 0) -0.34f else 0.34f
                buffers.targetX[i] = xOffset + wave + spread
                buffers.targetY[i] = y
                buffers.targetZ[i] = cos(t * 5.5f + stream * 1.8f) * 0.48f + spread * 0.6f
                buffers.role[i] = stream
            }
        }

        ParticleFormation.PULSE -> {
            val majorR = 0.68f
            val minorR = 0.28f
            for (i in 0 until n) {
                val u = (i.toFloat() / n) * 2f * PI.toFloat() * 13f
                val v = (i.toFloat() / n) * 2f * PI.toFloat() * 2f
                val r = majorR + minorR * cos(u)
                buffers.targetX[i] = r * cos(v)
                buffers.targetY[i] = minorR * sin(u)
                buffers.targetZ[i] = r * sin(v)
                buffers.role[i] = if (i % 4 == 0) 1 else 0
            }
        }
    }
}

@Composable
fun HyperParticleCanvas(
    formation: ParticleFormation,
    settings: ParticleFxSettings,
    modifier: Modifier = Modifier,
    burstTrigger: Int = 0,
    interactive: Boolean = true,
    centerYBias: Float = 0.5f,
    scaleMultiplier: Float = 1.0f
) {
    val buffers = remember { ParticleBuffers() }

    LaunchedEffect(formation) {
        populateTargets(buffers, formation)
    }

    var rotY by remember { mutableFloatStateOf(0.35f) }
    var rotX by remember { mutableFloatStateOf(0.28f) }
    var velRotY by remember { mutableFloatStateOf(0f) }
    var velRotX by remember { mutableFloatStateOf(0f) }

    var touchPoint by remember { mutableStateOf<Offset?>(null) }
    var shockwaveStrength by remember { mutableFloatStateOf(0f) }
    var timeSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0) {
            shockwaveStrength = 1.65f
            velRotY += 0.045f
        }
    }

    LaunchedEffect(settings.speed, settings.pulseStrength) {
        var lastNs = withFrameNanos { it }
        while (true) {
            withFrameNanos { nowNs ->
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs
                timeSec += dt * settings.speed

                // Smooth inertial rotation
                rotY += (0.38f * settings.speed * dt) + velRotY
                rotX += velRotX
                velRotY *= 0.93f
                velRotX *= 0.93f
                shockwaveStrength *= 0.92f

                // Smooth morphing interpolation towards target formation
                val morphRate = (dt * 5.2f).coerceIn(0.02f, 0.28f)
                val activeCount = floor(buffers.count * settings.density).toInt().coerceIn(80, buffers.count)

                for (i in 0 until activeCount) {
                    val jitter = sin(timeSec * 1.9f + buffers.phase[i]) * 0.015f * settings.pulseStrength
                    val tx = buffers.targetX[i] * (1f + jitter)
                    val ty = buffers.targetY[i] * (1f + jitter)
                    val tz = buffers.targetZ[i] * (1f + jitter)

                    buffers.curX[i] += (tx - buffers.curX[i]) * morphRate
                    buffers.curY[i] += (ty - buffers.curY[i]) * morphRate
                    buffers.curZ[i] += (tz - buffers.curZ[i]) * morphRate
                }
                frameTick++
            }
        }
    }

    val gestureModifier = if (interactive) {
        modifier
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    velRotY = (dragAmount.x * 0.0045f).coerceIn(-0.18f, 0.18f)
                    velRotX = (dragAmount.y * 0.0045f).coerceIn(-0.18f, 0.18f)
                    rotY += velRotY
                    rotX = (rotX + velRotX).coerceIn(-1.45f, 1.45f)
                    touchPoint = change.position
                    shockwaveStrength = (shockwaveStrength + 0.18f).coerceAtMost(1.2f)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    touchPoint = tapOffset
                    shockwaveStrength = 1.4f
                }
            }
    } else {
        modifier
    }

    Canvas(
        modifier = gestureModifier.fillMaxSize()
    ) {
        // Read frameTick so Compose invalidates cleanly each frame
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val cx = w * 0.5f
        val cy = h * centerYBias
        val baseRadius = (minOf(w, h) * 0.38f) * scaleMultiplier

        val cosY = cos(rotY)
        val sinY = sin(rotY)
        val cosX = cos(rotX)
        val sinX = sin(rotX)

        val activeCount = floor(buffers.count * settings.density).toInt().coerceIn(80, buffers.count)
        val pulseWave = 1f + sin(timeSec * 2.8f) * 0.055f * settings.pulseStrength + shockwaveStrength * 0.14f
        val fov = 3.2f
        val glow = settings.glowIntensity

        val pointer = touchPoint

        for (i in 0 until activeCount) {
            var px = buffers.curX[i] * pulseWave
            var py = buffers.curY[i] * pulseWave
            var pz = buffers.curZ[i] * pulseWave

            // Dynamic motion modulation per formation
            when (formation) {
                ParticleFormation.JARVIS_ORB -> {
                    if (buffers.role[i] == 1) {
                        val spin = timeSec * 1.4f * (if (i % 2 == 0) 1f else -1f)
                        val cs = cos(spin)
                        val sn = sin(spin)
                        val nx = px * cs - pz * sn
                        val nz = px * sn + pz * cs
                        px = nx
                        pz = nz
                    }
                }
                ParticleFormation.VORTEX -> {
                    val twist = timeSec * 1.8f + py * 1.5f
                    val cs = cos(twist)
                    val sn = sin(twist)
                    val nx = px * cs - pz * sn
                    val nz = px * sn + pz * cs
                    px = nx
                    pz = nz
                }
                ParticleFormation.GALACTIC -> {
                    py = ((py + 1f + timeSec * 0.25f) % 2f) - 1f
                }
                else -> {}
            }

            // 3D rotation around Y then X
            val x1 = px * cosY - pz * sinY
            val z1 = px * sinY + pz * cosY
            val y2 = py * cosX - z1 * sinX
            val z2 = py * sinX + z1 * cosX

            val perspective = fov / (fov + z2 + 1.4f)
            var sx = cx + x1 * baseRadius * perspective
            var sy = cy + y2 * baseRadius * perspective

            // Interactive touch repulsion
            if (pointer != null && shockwaveStrength > 0.05f) {
                val dx = sx - pointer.x
                val dy = sy - pointer.y
                val dist = hypot(dx, dy)
                val radiusInfluence = baseRadius * 0.85f
                if (dist in 1f..radiusInfluence) {
                    val push = (1f - dist / radiusInfluence) * shockwaveStrength * 34f
                    sx += (dx / dist) * push
                    sy += (dy / dist) * push
                }
            }

            val depthAlpha = ((perspective - 0.35f) / 0.9f).coerceIn(0.18f, 1.0f)
            val baseColor = when {
                buffers.role[i] == 1 -> lerp(ElectricBlue, QuantumCyan, buffers.colorMix[i])
                else -> lerp(HyperCobalt, NeonAzure, buffers.colorMix[i])
            }

            val r = (buffers.pointSize[i] * perspective * 1.15f).coerceIn(0.9f, 5.5f)
            val glowAlpha = (depthAlpha * 0.22f * glow).coerceIn(0.03f, 0.42f)
            val coreAlpha = (depthAlpha * (0.65f + 0.3f * glow)).coerceIn(0.2f, 0.98f)

            if (perspective > 0.52f && glow > 0.35f) {
                drawCircle(
                    color = baseColor.copy(alpha = glowAlpha),
                    radius = r * (2.6f + glow),
                    center = Offset(sx, sy),
                    blendMode = BlendMode.Plus
                )
            }

            drawCircle(
                color = if (abs(z2) < 0.25f && buffers.role[i] == 1) {
                    Color.White.copy(alpha = coreAlpha * 0.92f)
                } else {
                    baseColor.copy(alpha = coreAlpha)
                },
                radius = r,
                center = Offset(sx, sy),
                blendMode = BlendMode.Plus
            )
        }
    }
}
