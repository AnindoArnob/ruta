package com.omersusin.ruta.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.data.RutaSettings
import com.omersusin.ruta.ui.components.RutaCircleButton
import com.omersusin.ruta.ui.theme.RutaCoral
import com.omersusin.ruta.ui.theme.RutaHairline
import com.omersusin.ruta.ui.theme.RutaInk
import com.omersusin.ruta.ui.theme.RutaMuted
import com.omersusin.ruta.ui.theme.RutaPaper
import com.omersusin.ruta.ui.theme.RutaSheet
import com.omersusin.ruta.ui.theme.RutaTheme
import java.text.NumberFormat
import java.util.Locale

/**
 * Settings (v1): daily goal, distance unit, stride length, tracking pause.
 * Every change writes straight to DataStore via the callbacks.
 */
@Composable
fun SettingsContent(
    settings: RutaSettings,
    onBackClick: () -> Unit,
    onGoalChange: (Int) -> Unit,
    onUseKmChange: (Boolean) -> Unit,
    onStrideChange: (Float) -> Unit,
    onTrackingChange: (Boolean) -> Unit,
    onHeightChange: (Int) -> Unit,
    onWeightChange: (Float) -> Unit,
    onAutoPauseChange: (Boolean) -> Unit,
    onVoiceCuesChange: (Boolean) -> Unit,
    onSmartDetectChange: (Boolean) -> Unit,
    onAutoRecordChange: (Boolean) -> Unit = {},
    onAutoRecordDelayChange: (Int) -> Unit = {},
    onShowMarkerControlsChange: (Boolean) -> Unit,
    onCalibrateClick: () -> Unit = {},
    onShowNowPlayingChange: (Boolean) -> Unit,
    onHourlyReminderChange: (Boolean) -> Unit = {},
    onRestModeChange: (Boolean) -> Unit = {},
    nowPlayingAccessGranted: Boolean,
    onNowPlayingAccessClick: () -> Unit,
    stepSensorAvailable: Boolean,
    batteryExempt: Boolean = false,
    onRequestBatteryExemptionClick: () -> Unit = {},
    activityGranted: Boolean,
    lastRawSensorValue: Long?,
    locationGranted: Boolean,
    onRequestLocationClick: () -> Unit,
    onOpenSystemSettingsClick: () -> Unit,
    onExportBackupClick: () -> Unit = {},
    onExportCsvClick: () -> Unit = {},
    onImportClick: () -> Unit = {},
    dataStatusText: String? = null,
    hcAvailable: Boolean = false,
    hcGranted: Boolean = false,
    onHcConnectClick: () -> Unit = {},
    onHcSyncClick: () -> Unit = {},
    hcStatusText: String? = null,
    aiProvider: String = "groq",
    aiModel: String = "",
    hasAiKey: Boolean = false,
    aiStatusText: String? = null,
    onAiSave: (String, String, String) -> Unit = { _, _, _ -> },
    onAiClear: () -> Unit = {},
    onAiTest: (String, String, String) -> Unit = { _, _, _ -> },
    aiModels: List<String> = emptyList(),
    onAiFetchModels: (String, String) -> Unit = { _, _ -> },
) {
    val numberFormat = NumberFormat.getInstance(Locale.forLanguageTag("tr-TR"))
    var draftAiProvider by androidx.compose.runtime.remember(aiProvider) {
        androidx.compose.runtime.mutableStateOf(aiProvider)
    }
    var draftAiModel by androidx.compose.runtime.remember(aiModel) {
        androidx.compose.runtime.mutableStateOf(
            aiModel.ifBlank {
                com.omersusin.ruta.data.AiInsightsClient.providerById(aiProvider).defaultModel
            },
        )
    }
    var draftAiKey by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    var modelsMenuExpanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(aiModels) {
        if (aiModels.isNotEmpty() && draftAiModel.isBlank()) {
            draftAiModel = aiModels.first()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RutaPaper)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 36.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RutaCircleButton(onClick = onBackClick) {
                BackChevronIcon(modifier = Modifier.size(22.dp), color = RutaInk)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Ayarlar",
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                color = RutaInk,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Daily goal stepper.
        SettingsCard {
            Text("Günlük hedef", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Ana ekrandaki ilerleme halkası ve kalan adım bu hedefe göredir.",
                fontSize = 12.sp,
                color = RutaMuted,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StepperButton(sign = -1) {
                    onGoalChange((settings.goalSteps - 1000).coerceAtLeast(1000))
                }
                Text(
                    text = "${numberFormat.format(settings.goalSteps.toLong())} adım",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = RutaInk,
                )
                StepperButton(sign = 1) {
                    onGoalChange((settings.goalSteps + 1000).coerceAtMost(30000))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Distance unit.
        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Birim", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Mesafe tahminleri bu birimle gösterilir.",
                        fontSize = 12.sp,
                        color = RutaMuted,
                    )
                }
                UnitChip(label = "km", selected = settings.useKm) { onUseKmChange(true) }
                Spacer(modifier = Modifier.width(8.dp))
                UnitChip(label = "mi", selected = !settings.useKm) { onUseKmChange(false) }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Stride length.
        SettingsCard {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("Adım boyu", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = String.format(Locale.forLanguageTag("tr-TR"), "%.2f m", settings.strideMeters),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RutaInk,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Mesafe = adım × adım boyu. Ortalama yetişkin adımı ≈ 0,74 m.",
                fontSize = 12.sp,
                color = RutaMuted,
            )
            if (settings.heightCm > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                val suggestedStride = settings.heightCm * 0.00415f
                Surface(
                    modifier = Modifier.clickable {
                        onStrideChange(suggestedStride)
                    },
                    shape = RoundedCornerShape(50.dp),
                    color = RutaCoral,
                ) {
                    Text(
                        text = "Boydan hesapla: ${String.format(Locale.forLanguageTag("tr-TR"), "%.2f", suggestedStride)} m",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            val sliderState = rememberSliderState(
                value = settings.strideMeters,
                trackRange = 0.50f..1.10f,
            )
            LaunchedEffect(settings.strideMeters) {
                if (kotlin.math.abs(sliderState.value - settings.strideMeters) > 0.001f) {
                    sliderState.value = settings.strideMeters
                }
            }
            Slider(
                state = sliderState,
                onValueChange = onStrideChange,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = RutaCoral,
                    inactiveTrackColor = Color(0xFFE7E7E0),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.clickable(onClick = onCalibrateClick),
                shape = RoundedCornerShape(50.dp),
                color = RutaInk,
            ) {
                Text(
                    text = "100 m kalibrasyon yürüyüşü başlat",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Profile: height + weight (stride suggestion + kcal estimate).
        SettingsCard {
            Text("Profil", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Boy, adım boyu önerisini; kilo, kalori tahminini besler. İkisi de cihazda kalır.",
                fontSize = 12.sp,
                color = RutaMuted,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Boy", fontSize = 14.sp, color = RutaInk)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepperButton(sign = -1) {
                        onHeightChange(if (settings.heightCm <= 100) 0 else settings.heightCm - 1)
                    }
                    Text(
                        text = if (settings.heightCm > 0) "${settings.heightCm} cm" else "— cm",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RutaInk,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    StepperButton(sign = 1) {
                        onHeightChange(
                            if (settings.heightCm == 0) 170
                            else (settings.heightCm + 1).coerceAtMost(220),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Kilo", fontSize = 14.sp, color = RutaInk)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepperButton(sign = -1) {
                        onWeightChange(if (settings.weightKg <= 31f) 0f else settings.weightKg - 1f)
                    }
                    Text(
                        text = if (settings.weightKg > 0f) {
                            "${numberFormat.format(settings.weightKg.toDouble())} kg"
                        } else {
                            "— kg"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = RutaInk,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    StepperButton(sign = 1) {
                        onWeightChange(
                            if (settings.weightKg == 0f) 70f
                            else (settings.weightKg + 1f).coerceAtMost(200f),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Location permission status + actions.
        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Konum", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        if (locationGranted) {
                            "İzin açık — harita seni ortalar, yürüyüşler rotayı kaydeder."
                        } else {
                            "Haritanın seni ortalaması ve rota kaydı için konum izni gerekli."
                        },
                        fontSize = 12.sp,
                        color = RutaMuted,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    modifier = Modifier
                        .height(38.dp)
                        .clickable(
                            onClick = if (locationGranted) onOpenSystemSettingsClick
                            else onRequestLocationClick,
                        ),
                    shape = RoundedCornerShape(50.dp),
                    color = if (locationGranted) Color.White else RutaInk,
                ) {
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (locationGranted) "Sistem ayarları" else "İzin ver",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (locationGranted) RutaInk else Color.White,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Walk features (each independently toggleable).
        SettingsCard {
            Text(
                "Yürüyüş özellikleri",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = RutaInk,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Hepsi isteğe bağlı; kapattıkların devre dışı kalır.",
                fontSize = 12.sp,
                color = RutaMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))
            FeatureSwitchRow(
                title = "Otomatik süre duraklatma",
                description = "Mola süreleri hareket süresinden düşülür.",
                checked = settings.autoPauseEnabled,
                onCheckedChange = onAutoPauseChange,
            )
            Spacer(modifier = Modifier.height(12.dp))
            FeatureSwitchRow(
                title = "Sesli yönlendirme",
                description = "Her kilometrede ve molalarda sesli bilgi verir.",
                checked = settings.voiceCuesEnabled,
                onCheckedChange = onVoiceCuesChange,
            )
            Spacer(modifier = Modifier.height(12.dp))
            FeatureSwitchRow(
                title = "Akıllı yürüyüş algılama",
                description = "Adım ritminden yürüyüşü fark edip kaydetmeyi önerir.",
                checked = settings.smartWalkDetectEnabled,
                onCheckedChange = onSmartDetectChange,
            )
            Spacer(modifier = Modifier.height(12.dp))
            FeatureSwitchRow(
                title = "Otomatik kayıt",
                description = "Algılama yürüyüşü fark edince kaydı kendiliğinden başlatır (GPS açılır, kayıt bildirimi görünür). Kapalıyken bildirimle sorar. Akıllı algılama açıkken çalışır.",
                checked = settings.autoRecordEnabled,
                onCheckedChange = onAutoRecordChange,
            )
            if (settings.autoRecordEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "1 dk", 5 to "5 dk", 10 to "10 dk").forEach { (minutes, label) ->
                        val selected = settings.autoRecordDelayMinutes == minutes
                        Surface(
                            modifier = Modifier.clickable { onAutoRecordDelayChange(minutes) },
                            shape = RoundedCornerShape(50.dp),
                            color = if (selected) RutaInk else RutaSheet,
                            border = BorderStroke(1.dp, RutaHairline),
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else RutaInk,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "Yürüyüş kaç dakika aralıksız sürerse otomatik başlasın?",
                    fontSize = 11.sp,
                    color = RutaMuted,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            FeatureSwitchRow(
                title = "Marker butonları",
                description = "Canlı ekranda işaret ve fotoğraf butonlarını gösterir.",
                checked = settings.showMarkerControls,
                onCheckedChange = onShowMarkerControlsChange,
            )
            Spacer(modifier = Modifier.height(12.dp))
            FeatureSwitchRow(
                title = "Çalan müzik bilgisi",
                description = "Canlı ekranda çalan şarkının kapağını gösterir.",
                checked = settings.showNowPlaying,
                onCheckedChange = onShowNowPlayingChange,
            )
            Spacer(modifier = Modifier.height(12.dp))
            FeatureSwitchRow(
                title = "Saatlik hatırlatma",
                description = "Son saatte az adım kaldıysa günde birkaç kez nazikçe haber verir. Kapalıyken hiç bildirim gelmez.",
                checked = settings.hourlyReminderEnabled,
                onCheckedChange = onHourlyReminderChange,
            )
            Spacer(modifier = Modifier.height(12.dp))
            FeatureSwitchRow(
                title = "Dinlenme modu",
                description = "Hastalık veya mola için 7 gün serin korunur; dinlenmek de ilerlemektir.",
                checked = settings.restEndEpochDay > 0L &&
                    settings.restEndEpochDay >= java.time.LocalDate.now().toEpochDay(),
                onCheckedChange = onRestModeChange,
            )
            if (settings.showNowPlaying && !nowPlayingAccessGranted) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.clickable(onClick = onNowPlayingAccessClick),
                    shape = RoundedCornerShape(50.dp),
                    color = RutaInk,
                ) {
                    Text(
                        text = "Bildirim erişimi ver",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Data backup / export / restore (files the user keeps).
        SettingsCard {
            Text("Veri yedeği", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Verin cihazında kalır; yedeği kendin saklarsın. Fotoğraflar yedeğe dahil değildir, işaret notları dahil.",
                fontSize = 12.sp,
                color = RutaMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))
            DataActionButton(text = "JSON yedeği oluştur ve paylaş", filled = true, onClick = onExportBackupClick)
            Spacer(modifier = Modifier.height(8.dp))
            DataActionButton(text = "Adımları CSV olarak paylaş", filled = false, onClick = onExportCsvClick)
            Spacer(modifier = Modifier.height(8.dp))
            DataActionButton(text = "Yedekten geri yükle", filled = false, onClick = onImportClick)
            if (dataStatusText != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(dataStatusText, fontSize = 12.sp, color = RutaCoral, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Health Connect: one-way write of daily steps (never reads).
        SettingsCard {
            Text("Sağlık bağlantısı", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Günlük adım toplamların Health Connect'e yazılır; Ruta başka uygulamalardan veri okumaz.",
                fontSize = 12.sp,
                color = RutaMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))
            when {
                !hcAvailable -> Text(
                    text = "Bu cihazda Health Connect yok veya güncel değil.",
                    fontSize = 12.sp,
                    color = RutaMuted,
                )
                !hcGranted -> DataActionButton(
                    text = "Health Connect'e bağlan",
                    filled = true,
                    onClick = onHcConnectClick,
                )
                else -> {
                    Text(
                        text = "Bağlı · yalnızca adım yazılır, verin okunmaz.",
                        fontSize = 12.sp,
                        color = RutaMuted,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    DataActionButton(
                        text = "Son 30 günü gönder",
                        filled = true,
                        onClick = onHcSyncClick,
                    )
                }
            }
            if (hcStatusText != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(hcStatusText, fontSize = 12.sp, color = RutaCoral, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // BYOK AI insights (P5a): key encrypted at rest, aggregates only.
        SettingsCard {
            Text("AI içgörüler (kendi anahtarın)", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "İstatistik ekranında toplu verinle (rota/GPS asla gitmez) kısa yorum üretir. Anahtar cihazında şifreli saklanır; istek yalnızca sen butona basınca gider.",
                fontSize = 12.sp,
                color = RutaMuted,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.omersusin.ruta.data.AiInsightsClient.PROVIDERS.forEach { provider ->
                    val selected = provider.id == draftAiProvider
                    Surface(
                        modifier = Modifier
                            .height(36.dp)
                            .clickable {
                                draftAiProvider = provider.id
                                draftAiModel = provider.defaultModel
                            },
                        shape = RoundedCornerShape(50.dp),
                        color = if (selected) RutaInk else Color.Transparent,
                    ) {
                        Box(
                            modifier = if (selected) {
                                Modifier
                            } else {
                                Modifier.border(
                                    1.dp,
                                    RutaInk.copy(alpha = 0.35f),
                                    RoundedCornerShape(50.dp),
                                )
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = provider.displayName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else RutaInk,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 13.dp),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = draftAiKey,
                onValueChange = { draftAiKey = it },
                label = { Text("API anahtarın") },
                placeholder = {
                    Text(
                        if (hasAiKey) "Kayıtlı anahtar var (değiştirmek için yaz)" else "Anahtarını yapıştır",
                    )
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = draftAiModel,
                onValueChange = { draftAiModel = it },
                label = { Text("Model adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Modelleri getir",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RutaCoral,
                    modifier = Modifier
                        .clickable {
                            onAiFetchModels(draftAiProvider, draftAiKey.trim())
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                )
                if (aiModels.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box {
                        Text(
                            text = "Listeden seç",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RutaInk,
                            modifier = Modifier
                                .clickable { modelsMenuExpanded = true }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                        )
                        DropdownMenu(
                            expanded = modelsMenuExpanded,
                            onDismissRequest = { modelsMenuExpanded = false },
                            modifier = Modifier.heightIn(max = 320.dp),
                        ) {
                            aiModels.take(150).forEach { model ->
                                DropdownMenuItem(
                                    text = {
                                        Text(model, fontSize = 13.sp, maxLines = 1)
                                    },
                                    onClick = {
                                        draftAiModel = model
                                        modelsMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            DataActionButton(
                text = "Kaydet",
                filled = true,
                onClick = {
                    onAiSave(draftAiProvider, draftAiModel.trim(), draftAiKey.trim())
                    draftAiKey = ""
                },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    DataActionButton(
                        text = "Bağlantıyı test et",
                        filled = false,
                        onClick = {
                            onAiTest(
                                draftAiProvider,
                                draftAiModel.trim(),
                                draftAiKey.trim(),
                            )
                        },
                    )
                }
                if (hasAiKey) {
                    Box(modifier = Modifier.weight(1f)) {
                        DataActionButton(
                            text = "Anahtarı sil",
                            filled = false,
                            onClick = onAiClear,
                        )
                    }
                }
            }
            if (aiStatusText != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(aiStatusText, fontSize = 12.sp, color = RutaCoral, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Device diagnostics (why steps might be zero).
        SettingsCard {
            Text("Cihaz durumu", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Adım sayımı çalışmıyorsa buradan görürsün.",
                fontSize = 12.sp,
                color = RutaMuted,
            )
            Spacer(modifier = Modifier.height(10.dp))
            DiagnosticRow("Adım sensörü", if (stepSensorAvailable) "Var" else "Yok")
            DiagnosticRow("Aktivite izni", if (activityGranted) "Açık" else "Kapalı")
            DiagnosticRow(
                "Son sensör değeri",
                lastRawSensorValue?.let { numberFormat.format(it) } ?: "—",
            )
            DiagnosticRow(
                "Pil muafiyeti",
                if (batteryExempt) "Açık" else "Kapalı",
                last = batteryExempt,
            )
            if (!batteryExempt) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.clickable(onClick = onRequestBatteryExemptionClick),
                    shape = RoundedCornerShape(50.dp),
                    color = RutaInk,
                ) {
                    Text(
                        text = "Pil muafiyeti iste",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
                Text(
                    text = "Telefon üreticisinin pil tasarrufu adım sayımını arka planda durdurabilir. Muafiyet verirsen sayaç kesintisiz çalışır.",
                    fontSize = 11.sp,
                    color = RutaMuted,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tracking pause.
        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Adım takibi",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RutaInk,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Kapalıyken arka planda adım sayılmaz ve telefon açılışında takip başlamaz.",
                        fontSize = 12.sp,
                        color = RutaMuted,
                    )
                }
                Switch(
                    checked = settings.trackingEnabled,
                    onCheckedChange = onTrackingChange,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = RutaCoral,
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFE7E7E0),
                        uncheckedThumbColor = Color.White,
                        uncheckedBorderColor = RutaHairline,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String, last: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Text(label, fontSize = 13.sp, color = RutaMuted, modifier = Modifier.weight(1f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
    }
    if (!last) HorizontalDivider(color = RutaHairline)
}

@Composable
private fun FeatureSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RutaInk)
            Spacer(modifier = Modifier.height(2.dp))
            Text(description, fontSize = 12.sp, color = RutaMuted)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = RutaCoral,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFE7E7E0),
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = RutaHairline,
            ),
        )
    }
}

@Composable
private fun DataActionButton(text: String, filled: Boolean, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = RoundedCornerShape(50.dp),
        color = if (filled) RutaInk else Color.Transparent,
    ) {
        Box(
            modifier = if (filled) Modifier else Modifier.border(1.2.dp, RutaInk.copy(alpha = 0.35f), RoundedCornerShape(50.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (filled) Color.White else RutaInk,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = RutaSheet,
        shadowElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            content()
        }
    }
}

@Composable
private fun StepperButton(sign: Int, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = Modifier
            .size(40.dp)
            .border(1.dp, RutaHairline, CircleShape)
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = CircleShape,
        color = Color.White,
    ) {
        Canvas(modifier = Modifier.padding(12.dp)) {
            val w = size.width
            val h = size.height
            drawLine(
                color = RutaInk,
                start = Offset(w * 0.15f, h / 2f),
                end = Offset(w * 0.85f, h / 2f),
                strokeWidth = 2.2f,
                cap = StrokeCap.Round,
            )
            if (sign > 0) {
                drawLine(
                    color = RutaInk,
                    start = Offset(w / 2f, h * 0.15f),
                    end = Offset(w / 2f, h * 0.85f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun UnitChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .width(52.dp)
            .height(36.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50.dp),
        color = if (selected) RutaInk else Color.White,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(50.dp))
                    .border(
                        1.dp,
                        if (selected) RutaInk else RutaHairline,
                        RoundedCornerShape(50.dp),
                    ),
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White else RutaInk,
            )
        }
    }
}

@Composable
private fun BackChevronIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.width / 24f
        fun o(x: Float, y: Float) = Offset(x * s, y * s)
        val chevron = Path().apply {
            moveTo(o(14f, 5f).x, o(14f, 5f).y)
            lineTo(o(7f, 12f).x, o(7f, 12f).y)
            lineTo(o(14f, 19f).x, o(14f, 19f).y)
        }
        drawPath(
            chevron,
            color = color,
            style = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentPreview() {
    RutaTheme {
        SettingsContent(
            settings = RutaSettings(heightCm = 178, weightKg = 76f),
            onBackClick = {},
            onGoalChange = {},
            onUseKmChange = {},
            onStrideChange = {},
            onTrackingChange = {},
            onHeightChange = {},
            onWeightChange = {},
            onAutoPauseChange = {},
            onVoiceCuesChange = {},
            onSmartDetectChange = {},
            onShowMarkerControlsChange = {},
            onShowNowPlayingChange = {},
            nowPlayingAccessGranted = true,
            onNowPlayingAccessClick = {},
            stepSensorAvailable = true,
            activityGranted = true,
            lastRawSensorValue = 12345L,
            locationGranted = true,
            onRequestLocationClick = {},
            onOpenSystemSettingsClick = {},
        )
    }
}
