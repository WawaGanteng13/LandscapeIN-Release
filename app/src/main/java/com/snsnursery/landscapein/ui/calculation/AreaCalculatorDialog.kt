package com.snsnursery.landscapein.ui.calculation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.LabeledField
import kotlin.math.roundToInt

@Composable
fun AreaCalculatorDialog(
    initialAreaSqm: Float,
    onDismiss: () -> Unit,
    onApplyArea: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var areaSliderValue by remember { mutableStateOf(initialAreaSqm) }
    var lengthInput by remember { mutableStateOf("4.0") }
    var widthInput by remember { mutableStateOf("2.5") }
    var useDimensions by remember { mutableStateOf(false) }
    var lengthError by remember { mutableStateOf<String?>(null) }
    var widthError by remember { mutableStateOf<String?>(null) }

    val calculatedArea = if (useDimensions) {
        val l = lengthInput.toFloatOrNull() ?: 0f
        val w = widthInput.toFloatOrNull() ?: 0f
        l * w
    } else {
        areaSliderValue
    }

    // Kebutuhan bibit per luas
    val arachisCount = (calculatedArea * 20).roundToInt()
    val rumputGajahSlab = calculatedArea.roundToInt()
    val rombusaCount = (calculatedArea * 0.4f * 9).roundToInt().coerceAtLeast(3)
    val pupukKandangKarung = (calculatedArea * 0.5f).roundToInt().coerceAtLeast(1)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(AppCornerRadius),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("area_calculator_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Judul
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Calculate,
                                    contentDescription = "Kalkulator",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Kalkulator Kebutuhan Bibit",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Hitung bibit dari luas lahan",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Geser luas area
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Luas area tanam:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${String.format("%.1f", calculatedArea)} m2",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Slider(
                        value = areaSliderValue,
                        onValueChange = {
                            areaSliderValue = it
                            useDimensions = false
                            lengthError = null
                            widthError = null
                        },
                        valueRange = 1f..60f,
                        steps = 59,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Ukuran manual panjang dan lebar, label di atas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LabeledField(label = "Panjang (meter)", errorText = lengthError, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = lengthInput,
                            onValueChange = {
                                lengthInput = it
                                useDimensions = true
                                lengthError = null
                            },
                            placeholder = { Text("Contoh: 4.0", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            isError = lengthError != null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    LabeledField(label = "Lebar (meter)", errorText = widthError, modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = widthInput,
                            onValueChange = {
                                widthInput = it
                                useDimensions = true
                                widthError = null
                            },
                            placeholder = { Text("Contoh: 2.5", fontSize = 11.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            isError = widthError != null,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Hasil hitungan kebutuhan
                Surface(
                    shape = RoundedCornerShape(AppCornerRadius),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Perkiraan kebutuhan bibit:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        ResultItemRow("Arachis pintoi:", "$arachisCount pcs, jarak 20 cm")
                        ResultItemRow("Rumput gajah mini:", "$rumputGajahSlab slab")
                        ResultItemRow("Rombusa mini:", "$rombusaCount polybag")
                        ResultItemRow("Kompos matang:", "$pupukKandangKarung karung")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        if (useDimensions) {
                            val l = lengthInput.toFloatOrNull()
                            val w = widthInput.toFloatOrNull()
                            var valid = true
                            if (l == null || l < 0.5f || l > 250f) {
                                lengthError = "Isi panjang angka 0,5 sampai 250."
                                valid = false
                            }
                            if (w == null || w < 0.5f || w > 250f) {
                                widthError = "Isi lebar angka 0,5 sampai 250."
                                valid = false
                            }
                            if (!valid) return@Button
                            onApplyArea(l!! * w!!)
                        } else {
                            onApplyArea(areaSliderValue)
                        }
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("apply_area_btn")
                ) {
                    Text("Terapkan ke kanvas", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ResultItemRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    }
}
