package com.folio.vault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.folio.vault.ui.theme.FolioShapes
import com.folio.vault.ui.theme.FolioTheme
import com.folio.vault.ui.theme.FolioType

@Composable
fun BiometricLockScreen(
    onRequestUnlock: () -> Unit
) {
    val colors = FolioTheme.colors

    LaunchedEffect(Unit) {
        onRequestUnlock()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF369BFF), Color(0xFF0A6CFF)))
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Folio Locked",
            style = FolioType.largeTitle,
            color = colors.primaryLabel
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Authenticate with your biometrics or device PIN to access your private vault.",
            style = FolioType.rowSubtitle,
            color = colors.secondaryLabel,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Button(
            onClick = onRequestUnlock,
            shape = FolioShapes.groupedCard,
            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
        ) {
            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Unlock Folio",
                style = FolioType.rowTitle.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        }
    }
}
