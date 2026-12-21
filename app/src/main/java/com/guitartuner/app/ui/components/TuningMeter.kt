package com.guitartuner.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guitartuner.app.tuner.TuningStatus
import com.guitartuner.app.ui.theme.BorderSubtle
import com.guitartuner.app.ui.theme.TextSecondary
import com.guitartuner.app.ui.theme.TunerAmber
import com.guitartuner.app.ui.theme.TunerGreen
import com.guitartuner.app.ui.theme.TunerRed

/**
 * Horizontal tuning scale from -50 to +50 cents with a central ±5 cents green target zone
 * and an animated needle/indicator.
 */
@Composable
fun TuningMeter(
    cents: Double,
    tuningStatus: TuningStatus?,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val clampedCents = if (isActive && tuningStatus != null) {
        cents.toFloat().coerceIn(-50f, 50f)
    } else {
        0f
    }

    val animatedCents by animateFloatAsState(
        targetValue = clampedCents,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "centsNeedle"
    )

    val activeColor by animateColorAsState(
        targetValue = when {
            !isActive || tuningStatus == null -> TextSecondary
            tuningStatus == TuningStatus.IN_TUNE -> TunerGreen
            tuningStatus == TuningStatus.SLIGHTLY_FLAT ||
                tuningStatus == TuningStatus.SLIGHTLY_SHARP -> TunerAmber
            else -> TunerRed
        },
        label = "meterColor"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "♭ -50",
                color = TextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "0",
                color = if (tuningStatus == TuningStatus.IN_TUNE) TunerGreen else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "+50 ♯",
                color = TextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val width = size.width
            val height = size.height
            val centerX = width / 2f
            val trackY = height / 2f
            val padding = 16.dp.toPx()
            val usableWidth = width - padding * 2f

            // Background track
            drawRoundRect(
                color = BorderSubtle,
                topLeft = Offset(padding, trackY - 4.dp.toPx()),
                size = Size(usableWidth, 8.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // ±5 cents green target zone in the center
            val toleranceHalfWidth = (5f / 50f) * (usableWidth / 2f)
            drawRoundRect(
                color = TunerGreen.copy(alpha = 0.28f),
                topLeft = Offset(centerX - toleranceHalfWidth, trackY - 12.dp.toPx()),
                size = Size(toleranceHalfWidth * 2f, 24.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Tick marks every 10 cents
            for (tickCents in -50..50 step 10) {
                val x = centerX + (tickCents / 50f) * (usableWidth / 2f)
                val isCenter = tickCents == 0
                val tickHalfH = if (isCenter) 18.dp.toPx() else 9.dp.toPx()
                drawLine(
                    color = if (isCenter) TunerGreen else TextSecondary.copy(alpha = 0.55f),
                    start = Offset(x, trackY - tickHalfH),
                    end = Offset(x, trackY + tickHalfH),
                    strokeWidth = if (isCenter) 3.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Active needle/pointer
            if (isActive && tuningStatus != null) {
                val needleX = centerX + (animatedCents / 50f) * (usableWidth / 2f)
                drawLine(
                    color = activeColor,
                    start = Offset(needleX, trackY - 24.dp.toPx()),
                    end = Offset(needleX, trackY + 24.dp.toPx()),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = activeColor,
                    radius = 7.dp.toPx(),
                    center = Offset(needleX, trackY)
                )
                drawCircle(
                    color = Color(0xFF0D1117),
                    radius = 2.5.dp.toPx(),
                    center = Offset(needleX, trackY)
                )
            }
        }
    }
}
