package com.omersusin.ruta

import com.google.mlkit.genai.common.FeatureStatus
import com.omersusin.ruta.data.AiInsightsClient
import com.omersusin.ruta.data.LocalModelEngine
import com.omersusin.ruta.data.LocalModelStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalModelEngineTest {

    @Test
    fun catalogMarksOnlyAiCoreAsPublicApiSupported() {
        val publicEngines = LocalModelEngine.KNOWN_ENGINES.filter { it.publicApiSupported }
        assertEquals(listOf("com.google.android.aicore"), publicEngines.map { it.packageName })

        val oemPackages = LocalModelEngine.KNOWN_ENGINES
            .filterNot { it.publicApiSupported }
            .map { it.packageName }
            .toSet()
        assertTrue(oemPackages.contains("com.xiaomi.aicr"))
        assertTrue(oemPackages.contains("com.samsung.android.aicore"))
        assertTrue(oemPackages.contains("com.samsung.android.intellivoiceservice"))
        assertTrue(oemPackages.contains("com.huawei.hiai"))
    }

    @Test
    fun mapFeatureStatusCoversAllKnownStates() {
        assertEquals(LocalModelStatus.READY, LocalModelEngine.mapFeatureStatus(FeatureStatus.AVAILABLE))
        assertEquals(LocalModelStatus.DOWNLOADABLE, LocalModelEngine.mapFeatureStatus(FeatureStatus.DOWNLOADABLE))
        assertEquals(LocalModelStatus.DOWNLOADING, LocalModelEngine.mapFeatureStatus(FeatureStatus.DOWNLOADING))
        assertEquals(LocalModelStatus.UNAVAILABLE, LocalModelEngine.mapFeatureStatus(FeatureStatus.UNAVAILABLE))
    }

    @Test
    fun resolveDiscoveredEnginesMarksOemAsSystemOnly() {
        val discovered = LocalModelEngine.resolveDiscoveredEngines(
            installedPackages = setOf("com.xiaomi.aicr", "com.huawei.hiai"),
            geminiNanoStatus = LocalModelStatus.UNAVAILABLE,
        )
        assertEquals(2, discovered.size)
        assertTrue(discovered.all { it.status == LocalModelStatus.SYSTEM_ONLY })
        assertTrue(discovered.all { !it.usableInApp })
    }

    @Test
    fun resolveDiscoveredEnginesIncludesReadyAndDownloadableGeminiNano() {
        val discovered = LocalModelEngine.resolveDiscoveredEngines(
            installedPackages = setOf("com.google.android.aicore", "com.samsung.android.aicore"),
            geminiNanoStatus = LocalModelStatus.DOWNLOADABLE,
        )
        assertEquals(2, discovered.size)
        val nano = discovered.first { it.packageName == "com.google.android.aicore" }
        assertEquals(LocalModelStatus.DOWNLOADABLE, nano.status)
        assertTrue(nano.usableInApp)

        val samsung = discovered.first { it.packageName == "com.samsung.android.aicore" }
        assertEquals(LocalModelStatus.SYSTEM_ONLY, samsung.status)
        assertFalse(samsung.usableInApp)
    }

    @Test
    fun localProviderHelpersMatchLocalIdOnly() {
        assertTrue(AiInsightsClient.isLocalProvider(AiInsightsClient.LOCAL_PROVIDER_ID))
        assertFalse(AiInsightsClient.isLocalProvider("groq"))
        assertEquals(
            AiInsightsClient.LOCAL_PROVIDER_NAME,
            AiInsightsClient.displayNameFor(AiInsightsClient.LOCAL_PROVIDER_ID),
        )
        assertEquals("Groq", AiInsightsClient.displayNameFor("groq"))
    }

    @Test
    fun buildPromptHandlesTestPingAndPayload() {
        val ping = LocalModelEngine.buildPrompt("{}")
        assertTrue(ping.contains("Connection test"))
        val data = LocalModelEngine.buildPrompt("""{"goalSteps":10000}""")
        assertTrue(data.contains("goalSteps"))
        assertTrue(data.contains("Use only the numbers"))
    }

    @Test
    fun formatThrowableIncludesTypeWhenMessageMissing() {
        val npe = NullPointerException()
        assertEquals(
            "Could not initialize Gemini Nano (NullPointerException)",
            LocalModelEngine.formatThrowable(npe, "Could not initialize Gemini Nano"),
        )
        val withMsg = IllegalStateException("AICore missing")
        assertEquals(
            "IllegalStateException: AICore missing",
            LocalModelEngine.formatThrowable(withMsg, "Init failed"),
        )
    }

    @Test
    fun resolveDiscoveredEnginesPreservesDiagnosticDetail() {
        val discovered = LocalModelEngine.resolveDiscoveredEngines(
            installedPackages = setOf("com.google.android.aicore"),
            geminiNanoStatus = LocalModelStatus.UNAVAILABLE,
            geminiNanoDetail = "Init failed (NullPointerException)",
        )
        assertEquals(1, discovered.size)
        assertEquals("Init failed (NullPointerException)", discovered.first().detail)
    }
}
