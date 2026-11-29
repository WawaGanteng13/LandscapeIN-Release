package com.snsnursery.landscapein.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.data.model.WaterRequirement
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.AppSpace

/**
 * Lencana perawatan tanaman ringkas (cahaya, penyiraman, kategori) dalam Bahasa Indonesia.
 */
@Composable
fun CareBadgesRow(
    plant: PlantItem,
    modifier: Modifier = Modifier
) {
    val labelCahaya = when (plant.sunlight) {
        SunlightRequirement.FULL_SUN -> "Panas penuh"
        SunlightRequirement.PARTIAL_SHADE -> "Teduh sebagian"
        SunlightRequirement.SHADE -> "Tahan teduh"
    }
    val labelAir = when (plant.waterNeed) {
        WaterRequirement.LOW -> "Hemat air"
        WaterRequirement.MODERATE -> "Siram 1x sehari"
        WaterRequirement.HIGH -> "Suka lembap"
    }
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppSpace.S6),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CareChip(icon = Icons.Default.WbSunny, text = labelCahaya)
        CareChip(icon = Icons.Default.WaterDrop, text = labelAir)
        CareChip(icon = Icons.Default.Park, text = plant.category.title)
    }
}

@Composable
private fun CareChip(
    icon: ImageVector,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(AppCornerRadius),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = text,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
