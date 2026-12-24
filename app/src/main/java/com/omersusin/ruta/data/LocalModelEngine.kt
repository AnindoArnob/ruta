package com.omersusin.ruta.data

import android.content.Context
import android.content.pm.PackageManager
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Generation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Availability state for a built-in on-device AI engine.
 */
enum class LocalModelStatus {
    READY,
    DOWNLOADABLE,
    DOWNLOADING,
    SYSTEM_ONLY,
    UNAVAILABLE,
}

data class KnownAiEngine(
    val id: String,
    val name: String,
    val packageName: String,
    val publicApiSupported: Boolean,
)

data class LocalEngineInfo(
    val id: String,
    val name: String,
    val packageName: String,
    val status: LocalModelStatus,
    val usableInApp: Boolean,
    val detail: String? = null,
)

/**
 * Discovery and inference wrapper for built-in on-device AI engines.
 *
 * Uses the official ML Kit GenAI Prompt API (Android AICore / Gemini Nano)
 * for in-app inference. Proprietary OEM engines (Xiaomi HyperAI, Samsung
 * AI Core / Intelligence Service, Huawei HiAI) do not expose public
 * third-party prompt APIs, so they are surfaced honestly as system-only
 * when installed without bypassing Android signature permissions.
 */
object LocalModelEngine {

    const val AICORE_PACKAGE = "com.google.android.aicore"

    val KNOWN_ENGINES: List<KnownAiEngine> = listOf(
        KnownAiEngine(
            id = AiInsightsClient.LOCAL_PROVIDER_ID,
            name = "Gemini Nano (Android AICore)",
            packageName = AICORE_PACKAGE,
            publicApiSupported = true,
        ),
        KnownAiEngine(
            id = "xiaomi_hyperai",
            name = "Xiaomi HyperAI Engine",
            packageName = "com.xiaomi.aicr",
            publicApiSupported = false,
        ),
        KnownAiEngine(
            id = "samsung_aicore",
            name = "Samsung AI Core",
            packageName = "com.samsung.android.aicore",
            publicApiSupported = false,
        ),
        KnownAiEngine(
            id = "samsung_intelligence",
            name = "Samsung Intelligence Service",
            packageName = "com.samsung.android.intellivoiceservice",
            publicApiSupported = false,
        ),
        KnownAiEngine(
            id = "huawei_hiai",
            name = "Huawei HiAI Engine",
            packageName = "com.huawei.hiai",
            publicApiSupported = false,
        ),
    )

    internal fun mapFeatureStatus(status: Int): LocalModelStatus = when (status) {
        FeatureStatus.AVAILABLE -> LocalModelStatus.READY
        FeatureStatus.DOWNLOADABLE -> LocalModelStatus.DOWNLOADABLE
        FeatureStatus.DOWNLOADING -> LocalModelStatus.DOWNLOADING
        else -> LocalModelStatus.UNAVAILABLE
    }

    internal fun resolveDiscoveredEngines(
        installedPackages: Set<String>,
        geminiNanoStatus: LocalModelStatus?,
        geminiNanoDetail: String? = null,
    ): List<LocalEngineInfo> {
        val result = mutableListOf<LocalEngineInfo>()
        KNOWN_ENGINES.forEach { engine ->
            val installed = engine.packageName in installedPackages
            if (engine.publicApiSupported) {
                val effectiveStatus = geminiNanoStatus ?: LocalModelStatus.UNAVAILABLE
                if (installed || effectiveStatus != LocalModelStatus.UNAVAILABLE) {
                    result += LocalEngineInfo(
                        id = engine.id,
                        name = engine.name,
                        packageName = engine.packageName,
                        status = effectiveStatus,
                        usableInApp = effectiveStatus == LocalModelStatus.READY ||
                            effectiveStatus == LocalModelStatus.DOWNLOADABLE ||
                            effectiveStatus == LocalModelStatus.DOWNLOADING,
                        detail = geminiNanoDetail?.takeIf { it.isNotBlank() },
                    )
                }
            } else if (installed) {
                result += LocalEngineInfo(
                    id = engine.id,
                    name = engine.name,
                    packageName = engine.packageName,
                    status = LocalModelStatus.SYSTEM_ONLY,
                    usableInApp = false,
                )
            }
        }
        return result
    }

    internal fun buildPrompt(payloadJson: String): String {
        val systemPrompt = "You are the statistics interpreter for a walking app. " +
            "Use only the numbers in the JSON you are given; do not invent numbers, dates, or causes. " +
            "If the data is insufficient, say so. Do not give medical advice. " +
            "Write in English, at most 4 sentences, plain text."
        return if (payloadJson == "{}") {
            "$systemPrompt\n\nConnection test: reply with only \"ok\"."
        } else {
            "$systemPrompt\n\nInterpret this data:\n$payloadJson"
        }
    }

    internal fun formatThrowable(error: Throwable, fallback: String): String {
        val message = error.message?.takeIf { it.isNotBlank() }
        val type = error::class.java.simpleName.ifBlank { "Error" }
        return if (message != null) "$type: $message" else "$fallback ($type)"
    }

    private fun formatGenAiError(error: GenAiException): String {
        val message = error.message?.takeIf { it.isNotBlank() }
        return when {
            message == null -> "On-device AI error (GenAiException)"
            message.contains("BACKGROUND", ignoreCase = true) ->
                "Keep Ruta open while using Gemini Nano"
            else -> message
        }
    }

    private fun findInstalledKnownPackages(context: Context): Set<String> {
        val pm = context.packageManager
        val found = mutableSetOf<String>()
        KNOWN_ENGINES.forEach { engine ->
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(
                        engine.packageName,
                        PackageManager.PackageInfoFlags.of(0L),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(engine.packageName, 0)
                }
                found += engine.packageName
            } catch (_: PackageManager.NameNotFoundException) {
                // Not installed on this device.
            } catch (_: SecurityException) {
                // Package visibility denied by OS policy.
            }
        }
        return found
    }

    suspend fun discover(context: Context): List<LocalEngineInfo> {
        val installed = withContext(Dispatchers.IO) {
            findInstalledKnownPackages(context)
        }
        val (geminiStatus, geminiDetail) = probeGeminiNanoStatus()
        return resolveDiscoveredEngines(installed, geminiStatus, geminiDetail)
    }

    private suspend fun probeGeminiNanoStatus(): Pair<LocalModelStatus, String?> {
        val model = try {
            Generation.getClient()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return LocalModelStatus.UNAVAILABLE to formatThrowable(e, "Init failed")
        }
        return try {
            mapFeatureStatus(model.checkStatus()) to null
        } catch (e: CancellationException) {
            throw e
        } catch (e: GenAiException) {
            LocalModelStatus.UNAVAILABLE to formatGenAiError(e)
        } catch (e: Exception) {
            LocalModelStatus.UNAVAILABLE to formatThrowable(e, "Status check failed")
        } finally {
            runCatching { model.close() }
        }
    }

    suspend fun downloadGeminiNano(onBytesDownloaded: (Long) -> Unit): Result<Unit> {
        val model = try {
            Generation.getClient()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(
                AiInsightsClient.AiException(
                    0,
                    formatThrowable(e, "Could not initialize Gemini Nano"),
                ),
            )
        }
        return try {
            when (mapFeatureStatus(model.checkStatus())) {
                LocalModelStatus.READY -> Result.success(Unit)
                LocalModelStatus.UNAVAILABLE -> Result.failure(
                    AiInsightsClient.AiException(
                        0,
                        "Gemini Nano is not supported or unavailable on this device",
                    ),
                )
                else -> {
                    model.download().collect { status ->
                        when (status) {
                            is DownloadStatus.DownloadStarted -> Unit
                            is DownloadStatus.DownloadProgress ->
                                onBytesDownloaded(status.totalBytesDownloaded)
                            DownloadStatus.DownloadCompleted -> Unit
                            is DownloadStatus.DownloadFailed -> throw AiInsightsClient.AiException(
                                0,
                                status.e.message ?: "Gemini Nano download failed",
                            )
                        }
                    }
                    Result.success(Unit)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GenAiException) {
            Result.failure(AiInsightsClient.AiException(0, formatGenAiError(e)))
        } catch (e: Exception) {
            Result.failure(
                AiInsightsClient.AiException(0, formatThrowable(e, "Download failed")),
            )
        } finally {
            runCatching { model.close() }
        }
    }

    suspend fun generate(payloadJson: String): String {
        val model = try {
            Generation.getClient()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw AiInsightsClient.AiException(
                0,
                formatThrowable(e, "Could not initialize Gemini Nano"),
            )
        }
        return try {
            when (mapFeatureStatus(model.checkStatus())) {
                LocalModelStatus.DOWNLOADABLE -> throw AiInsightsClient.AiException(
                    0,
                    "Download Gemini Nano first in Settings",
                )
                LocalModelStatus.DOWNLOADING -> throw AiInsightsClient.AiException(
                    0,
                    "Gemini Nano is still downloading; try again when ready",
                )
                LocalModelStatus.UNAVAILABLE, LocalModelStatus.SYSTEM_ONLY ->
                    throw AiInsightsClient.AiException(
                        0,
                        "Gemini Nano is unavailable on this device",
                    )
                LocalModelStatus.READY -> Unit
            }
            val response = model.generateContent(buildPrompt(payloadJson))
            val text = response.candidates.firstOrNull()?.text?.trim()?.ifBlank { null }
            text ?: throw AiInsightsClient.AiException(
                0,
                "Gemini Nano returned an empty response",
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiInsightsClient.AiException) {
            throw e
        } catch (e: GenAiException) {
            throw AiInsightsClient.AiException(0, formatGenAiError(e))
        } catch (e: Exception) {
            throw AiInsightsClient.AiException(
                0,
                formatThrowable(e, "On-device generation failed"),
            )
        } finally {
            runCatching { model.close() }
        }
    }

    suspend fun testConnection() {
        generate("{}")
    }
}
