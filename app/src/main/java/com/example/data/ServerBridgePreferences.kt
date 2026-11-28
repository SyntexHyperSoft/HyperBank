package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private val Context.hyperDataStore: DataStore<Preferences> by preferencesDataStore(name = "hyperbank_prefs")

data class ParticleFxSettings(
    val density: Float = 0.85f,
    val speed: Float = 1.0f,
    val glowIntensity: Float = 1.0f,
    val pulseStrength: Float = 0.7f
)

data class ServerPingResult(
    val reachable: Boolean,
    val statusCode: Int?,
    val latencyMs: Long,
    val message: String
)

class ServerBridgePreferences(private val context: Context) {
    private val appContext = context.applicationContext

    private val densityKey = floatPreferencesKey("fx_density")
    private val speedKey = floatPreferencesKey("fx_speed")
    private val glowKey = floatPreferencesKey("fx_glow")
    private val pulseKey = floatPreferencesKey("fx_pulse")
    private val legacyServerUrlKey = stringPreferencesKey("legacy_server_url")

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    val fxSettings: Flow<ParticleFxSettings> = appContext.hyperDataStore.data.map { prefs ->
        ParticleFxSettings(
            density = prefs[densityKey] ?: 0.85f,
            speed = prefs[speedKey] ?: 1.0f,
            glowIntensity = prefs[glowKey] ?: 1.0f,
            pulseStrength = prefs[pulseKey] ?: 0.7f
        )
    }

    val legacyServerUrl: Flow<String> = appContext.hyperDataStore.data.map { prefs ->
        prefs[legacyServerUrlKey] ?: ""
    }

    suspend fun saveFxSettings(settings: ParticleFxSettings) {
        appContext.hyperDataStore.edit { prefs ->
            prefs[densityKey] = settings.density.coerceIn(0.25f, 1.0f)
            prefs[speedKey] = settings.speed.coerceIn(0.2f, 2.5f)
            prefs[glowKey] = settings.glowIntensity.coerceIn(0.3f, 1.5f)
            prefs[pulseKey] = settings.pulseStrength.coerceIn(0.0f, 1.5f)
        }
    }

    suspend fun saveLegacyServerUrl(url: String) {
        appContext.hyperDataStore.edit { prefs ->
            prefs[legacyServerUrlKey] = url.trim()
        }
    }

    suspend fun pingServer(rawUrl: String): ServerPingResult = withContext(Dispatchers.IO) {
        val normalized = rawUrl.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        val startNs = System.nanoTime()
        try {
            val request = Request.Builder().url(normalized).get().build()
            httpClient.newCall(request).execute().use { response ->
                val latency = (System.nanoTime() - startNs) / 1_000_000L
                ServerPingResult(
                    reachable = response.isSuccessful,
                    statusCode = response.code,
                    latencyMs = latency,
                    message = if (response.isSuccessful) {
                        "Сервер отвечает (HTTP ${response.code}, ${latency} мс)"
                    } else {
                        "Ответ сервера: HTTP ${response.code} (${latency} мс)"
                    }
                )
            }
        } catch (e: Exception) {
            val latency = (System.nanoTime() - startNs) / 1_000_000L
            ServerPingResult(
                reachable = false,
                statusCode = null,
                latencyMs = latency,
                message = e.localizedMessage ?: "Не удалось подключиться к серверу"
            )
        }
    }
}
