package com.guitartuner.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guitartuner.app.data.SignalState
import com.guitartuner.app.data.TunerState
import com.guitartuner.app.tuner.TuningStatus
import com.guitartuner.app.ui.components.PermissionBanner
import com.guitartuner.app.ui.components.StringSelector
import com.guitartuner.app.ui.components.TuningMeter
import com.guitartuner.app.ui.theme.BorderSubtle
import com.guitartuner.app.ui.theme.DarkBackground
import com.guitartuner.app.ui.theme.DarkSurface
import com.guitartuner.app.ui.theme.TextPrimary
import com.guitartuner.app.ui.theme.TextSecondary
import com.guitartuner.app.ui.theme.TunerAmber
import com.guitartuner.app.ui.theme.TunerGreen
import com.guitartuner.app.ui.theme.TunerRed
import java.util.Locale

@Composable
fun TunerScreen(
    state: TunerState,
    onToggleListening: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Scaffold(
        containerColor = DarkBackground
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Header / App name
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Guitar Tuner",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Afinador Cromático • A4 = 440 Hz",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Permission banner if denied
            if (state.signalState == SignalState.PERMISSION_DENIED) {
                PermissionBanner(
                    permanentlyDenied = state.permissionPermanentlyDenied,
                    onRequestPermission = onRequestPermission,
                    onOpenSettings = onOpenSettings
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            // 2-6. Central Note + Frequencies + Cents + Visual Meter
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = DarkSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (state.tuningStatus == TuningStatus.IN_TUNE) {
                        TunerGreen.copy(alpha = 0.7f)
                    } else {
                        BorderSubtle
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Detected note
                    val noteText = state.detectedNote?.fullName ?: "—"
                    val solfegeText = state.detectedNote?.let { note ->
                        val stringTag = state.matchedString?.let { " • ${it.stringNumber}ª corda" } ?: ""
                        "${note.solfege}$stringTag"
                    } ?: "Aguardando som"

                    val noteColor = when (state.tuningStatus) {
                        TuningStatus.IN_TUNE -> TunerGreen
                        TuningStatus.SLIGHTLY_FLAT, TuningStatus.SLIGHTLY_SHARP -> TunerAmber
                        TuningStatus.VERY_FLAT, TuningStatus.VERY_SHARP -> TunerRed
                        null -> TextSecondary
                    }

                    Text(
                        text = noteText,
                        fontSize = 72.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (state.signalState == SignalState.DETECTED) noteColor else TextSecondary
                    )

                    Text(
                        text = solfegeText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Visual horizontal tuning meter
                    TuningMeter(
                        cents = state.centsOffset,
                        tuningStatus = state.tuningStatus,
                        isActive = state.signalState == SignalState.DETECTED
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Status guidance message
                    val (statusMessage, statusColor) = resolveStatusMessage(state)
                    Text(
                        text = statusMessage,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Frequency & Cents metrics row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        MetricItem(
                            label = "Detectada",
                            value = state.detectedFrequencyHz?.let {
                                String.format(Locale.US, "%.2f Hz", it)
                            } ?: "— Hz"
                        )
                        MetricItem(
                            label = "Referência",
                            value = state.detectedNote?.let {
                                String.format(Locale.US, "%.2f Hz", it.referenceFrequencyHz)
                            } ?: "— Hz"
                        )
                        MetricItem(
                            label = "Desvio",
                            value = if (state.signalState == SignalState.DETECTED) {
                                String.format(Locale.US, "%+.1f ¢", state.centsOffset)
                            } else {
                                "— ¢"
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 7. Six standard strings
            StringSelector(
                strings = state.standardStrings,
                matchedString = state.matchedString,
                tuningStatus = state.tuningStatus
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 8. Large Start/Stop button
            Button(
                onClick = {
                    if (!state.hasRecordPermission && !state.isListening) {
                        onRequestPermission()
                    } else {
                        onToggleListening()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isListening) DarkSurface else TunerGreen,
                    contentColor = if (state.isListening) TextPrimary else DarkBackground
                ),
                border = if (state.isListening) BorderStroke(1.5.dp, TunerRed.copy(alpha = 0.8f)) else null
            ) {
                Icon(
                    imageVector = if (state.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = if (state.isListening) "Parar Afinação" else "Iniciar Afinação",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = TextPrimary
        )
    }
}

private fun resolveStatusMessage(state: TunerState): Pair<String, androidx.compose.ui.graphics.Color> {
    return when (state.signalState) {
        SignalState.IDLE -> "Toque em Iniciar e dedilhe uma corda" to TextSecondary
        SignalState.PERMISSION_DENIED -> "Permissão de microfone negada" to TunerRed
        SignalState.MICROPHONE_UNAVAILABLE -> "Microfone indisponível neste dispositivo" to TunerRed
        SignalState.LISTENING_NO_SOUND -> "Nenhum som detectado — toque uma corda" to TextSecondary
        SignalState.UNIDENTIFIED_FREQUENCY -> "Frequência não identificada — toque mais próximo do microfone" to TunerAmber
        SignalState.DETECTED -> when (state.tuningStatus) {
            TuningStatus.VERY_FLAT -> "Muito grave (Flat) — aperte a corda ↑" to TunerRed
            TuningStatus.SLIGHTLY_FLAT -> "Pouco grave — aperte levemente ↑" to TunerAmber
            TuningStatus.IN_TUNE -> "Afinada (In Tune) ✓" to TunerGreen
            TuningStatus.SLIGHTLY_SHARP -> "Pouco aguda — afrouxe levemente ↓" to TunerAmber
            TuningStatus.VERY_SHARP -> "Muito aguda (Sharp) — afrouxe a corda ↓" to TunerRed
            null -> "Analisando..." to TextSecondary
        }
    }
}
