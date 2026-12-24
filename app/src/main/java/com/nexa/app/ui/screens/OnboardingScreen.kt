package com.nexa.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexa.app.ui.components.NexaAuroraBackdrop
import com.nexa.app.ui.components.nexaGlassPanel
import com.nexa.app.ui.theme.LocalNexaGlass

@Composable
fun OnboardingScreen(
    onImportJsonClick: () -> Unit,
    onStartFreshClick: () -> Unit
) {
    val g = LocalNexaGlass.current
    NexaAuroraBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp)
                .fillMaxWidth()
                .nexaGlassPanel(shape = RoundedCornerShape(26.dp), strong = true, accentBorder = g.neonCyan)
                .padding(26.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = g.neonCyan,
                modifier = Modifier.size(60.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "NEXA",
                style = MaterialTheme.typography.headlineMedium,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "100% offline, air-gapped native schedule checker, personal notes, horizon goals, and detox tracker. Zero network permissions.",
                style = MaterialTheme.typography.bodyMedium,
                color = g.subtleText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(26.dp))
            Button(
                onClick = onImportJsonClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Import JSON (2.0.0–5.0.0 / Encrypted)")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onStartFreshClick,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Start Fresh")
            }
        }
    }
}
