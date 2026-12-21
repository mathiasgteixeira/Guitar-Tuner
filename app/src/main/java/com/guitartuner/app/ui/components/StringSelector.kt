package com.guitartuner.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guitartuner.app.tuner.GuitarString
import com.guitartuner.app.tuner.TuningStatus
import com.guitartuner.app.ui.theme.BorderSubtle
import com.guitartuner.app.ui.theme.DarkSurface
import com.guitartuner.app.ui.theme.DarkSurfaceElevated
import com.guitartuner.app.ui.theme.TextPrimary
import com.guitartuner.app.ui.theme.TextSecondary
import com.guitartuner.app.ui.theme.TunerAmber
import com.guitartuner.app.ui.theme.TunerGreen
import com.guitartuner.app.ui.theme.TunerGreenMuted

/**
 * Displays the 6 standard guitar strings (E2 A2 D3 G3 B3 E4) and highlights
 * the currently matched string.
 */
@Composable
fun StringSelector(
    strings: List<GuitarString>,
    matchedString: GuitarString?,
    tuningStatus: TuningStatus?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Afinação Padrão (E Standard)",
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            strings.forEach { guitarString ->
                val isMatched = matchedString?.stringNumber == guitarString.stringNumber
                val isInTune = isMatched && tuningStatus == TuningStatus.IN_TUNE

                val containerColor = when {
                    isInTune -> TunerGreenMuted
                    isMatched -> DarkSurfaceElevated
                    else -> DarkSurface
                }
                val borderColor = when {
                    isInTune -> TunerGreen
                    isMatched -> TunerAmber
                    else -> BorderSubtle
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = containerColor,
                    border = BorderStroke(
                        width = if (isMatched) 1.5.dp else 1.dp,
                        color = borderColor
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${guitarString.stringNumber}ª",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = guitarString.label,
                            color = if (isInTune) TunerGreen else TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = guitarString.solfege,
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "%.0f".format(guitarString.frequencyHz),
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
