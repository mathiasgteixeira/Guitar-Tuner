package com.guitartuner.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guitartuner.app.ui.theme.DarkSurfaceElevated
import com.guitartuner.app.ui.theme.TextPrimary
import com.guitartuner.app.ui.theme.TextSecondary
import com.guitartuner.app.ui.theme.TunerGreen
import com.guitartuner.app.ui.theme.TunerRed

@Composable
fun PermissionBanner(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DarkSurfaceElevated,
        border = BorderStroke(1.dp, TunerRed.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Permissão de microfone necessária",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (permanentlyDenied) {
                    "O acesso ao microfone foi negado permanentemente. Habilite nas configurações do aplicativo para afinar seu instrumento."
                } else {
                    "O Guitar Tuner precisa do microfone para analisar a frequência das cordas em tempo real."
                },
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TunerGreen),
                border = BorderStroke(1.dp, TunerGreen)
            ) {
                Text(
                    text = if (permanentlyDenied) "Abrir Configurações" else "Permitir Microfone",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
