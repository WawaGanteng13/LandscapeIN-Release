package com.snsnursery.landscapein.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.snsnursery.landscapein.data.model.SourcingRequest
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.EmptyState
import com.snsnursery.landscapein.ui.theme.LabeledField

@Composable
fun AdminDashboardDialog(
    uiState: LandscapeUiState,
    onDismiss: () -> Unit,
    onFulfillRequest: (String, Long) -> Unit,
    onUpdateInternalPrice: (String, Long, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(AppCornerRadius),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .testTag("admin_dashboard_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
            ) {
                // Judul
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.AdminPanelSettings,
                                    contentDescription = "Admin",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Panel Admin dan Mitra",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${uiState.tenantCompanyName}, kelola stok",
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
                                Icon(Icons.Default.PendingActions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Permintaan (${uiState.sourcingRequests.size})", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Inventory, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stok dan Harga", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (selectedTab == 0) {
                    // Permintaan sourcing sebagai baris
                    if (uiState.sourcingRequests.isEmpty()) {
                        EmptyState(
                            title = "Belum ada permintaan sourcing",
                            message = "Permintaan dari mode eksternal akan tampil di sini untuk diberi harga.",
                            actionLabel = "Tutup",
                            onAction = onDismiss
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            items(uiState.sourcingRequests) { req ->
                                SourcingRequestCard(
                                    request = req,
                                    onFulfill = { price -> onFulfillRequest(req.id, price) }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }
                    }
                } else {
                    // Stok internal sebagai baris
                    val internalPlants = uiState.availablePlants.filter { it.isInternalInventory }
                    if (internalPlants.isEmpty()) {
                        EmptyState(
                            title = "Stok internal kosong",
                            message = "Tidak ada tanaman internal pada filter saat ini. Buka katalog untuk memuat ulang.",
                            actionLabel = "Tutup",
                            onAction = onDismiss
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            items(internalPlants) { plant ->
                                InventoryItemAdminCard(
                                    plant = plant,
                                    onSave = { newPrice, newStock ->
                                        onUpdateInternalPrice(plant.id, newPrice, newStock)
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SourcingRequestCard(
    request: SourcingRequest,
    onFulfill: (Long) -> Unit
) {
    var priceInput by remember { mutableStateOf(if (request.quotedPriceIdr > 0) request.quotedPriceIdr.toString() else "") }
    var priceError by remember { mutableStateOf<String?>(null) }
    var isEditing by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = request.speciesName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${request.botanicalName}, jml: ${request.quantityRequested} unit",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(AppCornerRadius),
                color = if (request.status.contains("DISETUJUI")) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Text(
                    text = if (request.status.contains("DISETUJUI")) "Sudah diberi harga" else "Perlu review",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (request.status.contains("DISETUJUI")) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Pemohon: ${request.clientName} (${request.clientPhone})",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (isEditing) {
            LabeledField(label = "Harga satuan (Rp)", errorText = priceError) {
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { priceInput = it; priceError = null },
                    placeholder = { Text("Contoh: 75000", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = priceError != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val price = priceInput.toLongOrNull()
                        if (price == null || price <= 0) {
                            priceError = "Isi harga angka lebih dari 0."
                            return@Button
                        }
                        onFulfill(price)
                        isEditing = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Simpan harga", fontSize = 11.sp)
                }
                Button(
                    onClick = { isEditing = false; priceError = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Batal", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (request.quotedPriceIdr > 0)
                        "Penawaran: Rp ${String.format("%,d", request.quotedPriceIdr)}"
                    else
                        "Harga belum ditentukan",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(
                    onClick = { isEditing = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Atur harga", fontSize = 10.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
    }
}

@Composable
fun InventoryItemAdminCard(
    plant: com.snsnursery.landscapein.data.model.PlantItem,
    onSave: (Long, Int) -> Unit
) {
    var priceText by remember { mutableStateOf(plant.priceIdr.toString()) }
    var stockText by remember { mutableStateOf(plant.currentStock.toString()) }
    var priceError by remember { mutableStateOf<String?>(null) }
    var stockError by remember { mutableStateOf<String?>(null) }
    var isEditing by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(plant.commonName, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(plant.botanicalName, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            IconButton(onClick = { isEditing = !isEditing }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Ubah", modifier = Modifier.size(16.dp))
            }
        }

        if (isEditing) {
            Spacer(modifier = Modifier.height(6.dp))
            LabeledField(label = "Harga (Rp)", errorText = priceError) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; priceError = null },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = priceError != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LabeledField(label = "Stok (unit)", errorText = stockError) {
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it; stockError = null },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = stockError != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    val p = priceText.toLongOrNull()
                    val s = stockText.toIntOrNull()
                    var valid = true
                    if (p == null || p <= 0) {
                        priceError = "Harga harus angka lebih dari 0."
                        valid = false
                    }
                    if (s == null || s < 0) {
                        stockError = "Stok harus angka 0 atau lebih."
                        valid = false
                    }
                    if (!valid) return@Button
                    onSave(p!!, s!!)
                    isEditing = false
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Perbarui data stok", fontSize = 11.sp)
            }
        } else {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Harga: Rp ${String.format("%,d", plant.priceIdr)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                Text("Stok: ${plant.currentStock} unit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
