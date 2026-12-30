package com.folio.vault.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object FolioShapes {
    val groupedCard = RoundedCornerShape(14.dp)
    val gridTile = RoundedCornerShape(16.dp)
    val searchPill = RoundedCornerShape(12.dp)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val contextMenu = RoundedCornerShape(16.dp)
    val chip = RoundedCornerShape(50)
}

val FolioMaterialShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)
