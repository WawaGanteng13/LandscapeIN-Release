package com.snsnursery.landscapein.ui.catalog

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.snsnursery.landscapein.R
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.data.model.SunlightRequirement
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.LabeledField
import java.util.UUID

@Composable
fun CustomPlantPhotoDialog(
    onDismiss: () -> Unit,
    onAddCustomPlant: (PlantItem, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    var plantName by remember { mutableStateOf("") }
    var botanicalName by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("50000") }
    var selectedCategory by remember { mutableStateOf(PlantCategory.SHRUB_PERDU) }
    var localPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var internetUrl by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            localPhotoUri = uri
            photoError = null
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(AppCornerRadius),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .testTag("custom_plant_photo_dialog")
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
                                    Icons.Default.AddPhotoAlternate,
                                    contentDescription = "Tanaman foto",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Tambah Tanaman dari Foto",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Foto asli dari galeri atau tautan",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Sumber foto
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Foto dari HP", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tautan gambar", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Pratinjau foto
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(AppCornerRadius)
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            RoundedCornerShape(AppCornerRadius)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selectedTab == 0 && localPhotoUri != null) {
                        AsyncImage(
                            model = localPhotoUri,
                            contentDescription = "Pratinjau foto",
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else if (selectedTab == 1 && internetUrl.isNotBlank()) {
                        AsyncImage(
                            model = internetUrl,
                            contentDescription = "Pratinjau tautan",
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.CloudDownload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (selectedTab == 0) "Belum ada foto dipilih" else "Tempel tautan foto tanaman",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (selectedTab == 0) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(40.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pilih foto dari galeri HP", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    LabeledField(label = "Tautan gambar", errorText = null) {
                        OutlinedTextField(
                            value = internetUrl,
                            onValueChange = { internetUrl = it; photoError = null },
                            placeholder = { Text("https://contoh.com/tanaman.png", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                if (photoError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(photoError ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Nama tanaman, label di atas
                LabeledField(label = "Nama tanaman", errorText = nameError) {
                    OutlinedTextField(
                        value = plantName,
                        onValueChange = { plantName = it; nameError = null },
                        placeholder = { Text("Contoh: Monstera Variegata", fontSize = 11.sp) },
                        singleLine = true,
                        isError = nameError != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LabeledField(label = "Nama latin (opsional)", errorText = null) {
                    OutlinedTextField(
                        value = botanicalName,
                        onValueChange = { botanicalName = it },
                        placeholder = { Text("Contoh: Monstera deliciosa", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LabeledField(label = "Estimasi harga per unit (Rp)", errorText = priceError) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it; priceError = null },
                        placeholder = { Text("Contoh: 50000", fontSize = 11.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = priceError != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        var valid = true
                        if (plantName.trim().length < 3) {
                            nameError = "Isi nama tanaman minimal 3 huruf."
                            valid = false
                        }
                        val price = priceText.toLongOrNull()
                        if (price == null || price < 0) {
                            priceError = "Harga harus angka 0 atau lebih."
                            valid = false
                        }
                        if (selectedTab == 0 && localPhotoUri == null) {
                            photoError = "Pilih foto dari galeri dulu."
                            valid = false
                        }
                        if (selectedTab == 1 && !internetUrl.trim().lowercase().startsWith("http")) {
                            photoError = "Tautan harus diawali http."
                            valid = false
                        }
                        if (!valid) return@Button

                        val finalName = plantName.trim()
                        val finalLatin = if (botanicalName.isNotBlank()) botanicalName.trim() else "Tanaman foto pelanggan"

                        val customPlant = PlantItem(
                            id = "cust-photo-${UUID.randomUUID().toString().take(6)}",
                            botanicalName = finalLatin,
                            commonName = finalName,
                            category = selectedCategory,
                            priceIdr = price ?: 50000L,
                            currentStock = 1,
                            densityPerSqm = 1,
                            spacingCm = 50,
                            sunlight = SunlightRequirement.FULL_SUN,
                            floweringNotes = "Foto asli pilihan pengguna",
                            description = "Tanaman foto asli yang diunggah pengguna untuk simulasi kanvas.",
                            drawableResId = R.drawable.real_ketapang_kencana,
                            realPhotoResId = null,
                            imageUrl = if (selectedTab == 1 && internetUrl.isNotBlank()) internetUrl.trim() else null,
                            sampleCalculationTip = "1 unit sesuai rancangan kanvas",
                            isInternalInventory = false,
                            needsAdminQuote = false
                        )

                        val photoUriStr = if (selectedTab == 0) localPhotoUri?.toString() else null
                        onAddCustomPlant(customPlant, photoUriStr)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Taruh foto ke kanvas", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
