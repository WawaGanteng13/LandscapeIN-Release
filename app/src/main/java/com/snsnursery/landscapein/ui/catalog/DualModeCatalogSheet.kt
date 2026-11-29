package com.snsnursery.landscapein.ui.catalog

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.snsnursery.landscapein.data.model.ClimateFilter
import com.snsnursery.landscapein.data.model.EnvironmentType
import com.snsnursery.landscapein.data.model.PlantCategory
import com.snsnursery.landscapein.data.model.PlantItem
import com.snsnursery.landscapein.ui.LandscapeUiState
import com.snsnursery.landscapein.ui.components.CareBadgesRow
import com.snsnursery.landscapein.ui.theme.AppCornerRadius
import com.snsnursery.landscapein.ui.theme.EmptyState
import com.snsnursery.landscapein.ui.theme.ErrorState
import com.snsnursery.landscapein.ui.theme.InfoBanner
import com.snsnursery.landscapein.ui.theme.LabeledField
import com.snsnursery.landscapein.ui.theme.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DualModeCatalogSheet(
    uiState: LandscapeUiState,
    onDismiss: () -> Unit,
    onSelectPlant: (PlantItem) -> Unit,
    onSetCatalogMode: (Boolean) -> Unit,
    onFilterCategory: (PlantCategory?) -> Unit,
    onFilterClimate: (ClimateFilter) -> Unit,
    onFilterEnvironment: (EnvironmentType?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onRetryCatalog: () -> Unit = {},
    onResetFilters: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.testTag("dual_mode_catalog_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .padding(horizontal = 16.dp)
        ) {
            // Judul lembar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Koleksi Tanaman Lanskap",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (uiState.isInternalCatalogMode)
                            "Stok internal SNS Nursery, harga pasti"
                        else
                            "Spesies luar, perlu penawaran admin",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Pemilih mode katalog
            TabRow(
                selectedTabIndex = if (uiState.isInternalCatalogMode) 0 else 1,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(AppCornerRadius))
                    .testTag("catalog_mode_tabs")
            ) {
                Tab(
                    selected = uiState.isInternalCatalogMode,
                    onClick = { onSetCatalogMode(true) },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Katalog Internal SNS", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                )
                Tab(
                    selected = !uiState.isInternalCatalogMode,
                    onClick = { onSetCatalogMode(false) },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pencarian Eksternal", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Pencarian, filter, dan daftar tanaman dalam satu LazyColumn agar nyaman di layar ringkas
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(0.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("catalog_content_list")
            ) {
                item(key = "catalog_search_and_filters") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LabeledField(label = "Cari tanaman", errorText = null) {
                            OutlinedTextField(
                                value = uiState.catalogSearchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        if (uiState.isInternalCatalogMode)
                                            "Contoh: Arachis, Ketapang, Pucuk Merah"
                                        else
                                            "Contoh: Bonsai Serut, Sikas, Philodendron",
                                        fontSize = 13.sp
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Cari") },
                                singleLine = true,
                                shape = RoundedCornerShape(AppCornerRadius),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("catalog_search_input")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (!uiState.isInternalCatalogMode) {
                            InfoBanner(
                                message = "Tanaman dari mode eksternal otomatis dicatat sebagai permintaan sourcing agar admin menyiapkan survei dan harga resmi."
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Filter kategori
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = uiState.selectedCategory == null,
                                    onClick = { onFilterCategory(null) },
                                    label = { Text("Semua Jenis", fontSize = 11.sp) }
                                )
                            }
                            PlantCategory.values().forEach { cat ->
                                item {
                                    FilterChip(
                                        selected = uiState.selectedCategory == cat,
                                        onClick = { onFilterCategory(if (uiState.selectedCategory == cat) null else cat) },
                                        label = { Text(cat.title, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Filter lingkungan dan iklim
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = uiState.activeEnvironmentFilter == EnvironmentType.OUTDOOR,
                                    onClick = {
                                        onFilterEnvironment(
                                            if (uiState.activeEnvironmentFilter == EnvironmentType.OUTDOOR) null else EnvironmentType.OUTDOOR
                                        )
                                    },
                                    label = { Text("Luar ruang", fontSize = 11.sp) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = uiState.activeEnvironmentFilter == EnvironmentType.INDOOR_SEMI,
                                    onClick = {
                                        onFilterEnvironment(
                                            if (uiState.activeEnvironmentFilter == EnvironmentType.INDOOR_SEMI) null else EnvironmentType.INDOOR_SEMI
                                        )
                                    },
                                    label = { Text("Semi-indoor", fontSize = 11.sp) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = uiState.activeClimateFilter == ClimateFilter.FULL_SUN,
                                    onClick = {
                                        onFilterClimate(
                                            if (uiState.activeClimateFilter == ClimateFilter.FULL_SUN) ClimateFilter.ALL else ClimateFilter.FULL_SUN
                                        )
                                    },
                                    label = { Text("Tahan panas", fontSize = 11.sp) }
                                )
                            }
                            item {
                                FilterChip(
                                    selected = uiState.activeClimateFilter == ClimateFilter.DROUGHT_TOLERANT,
                                    onClick = {
                                        onFilterClimate(
                                            if (uiState.activeClimateFilter == ClimateFilter.DROUGHT_TOLERANT) ClimateFilter.ALL else ClimateFilter.DROUGHT_TOLERANT
                                        )
                                    },
                                    label = { Text("Hemat air", fontSize = 11.sp) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                when {
                    uiState.isCatalogLoading -> {
                        item(key = "catalog_loading") {
                            LoadingState(message = "Memuat katalog tanaman...")
                        }
                    }
                    uiState.catalogError != null -> {
                        item(key = "catalog_error") {
                            ErrorState(
                                judul = "Katalog gagal dimuat",
                                message = uiState.catalogError,
                                onRetry = onRetryCatalog
                            )
                        }
                    }
                    uiState.availablePlants.isEmpty() -> {
                        item(key = "catalog_empty") {
                            EmptyState(
                                title = "Tidak ada tanaman yang cocok",
                                message = "Coba kata kunci lain atau atur ulang filter kategori dan iklim.",
                                actionLabel = "Atur ulang filter",
                                onAction = {
                                    if (onResetFilters != null) {
                                        onResetFilters()
                                    } else {
                                        onSearchQueryChange("")
                                        onFilterCategory(null)
                                        onFilterClimate(ClimateFilter.ALL)
                                        onFilterEnvironment(null)
                                    }
                                }
                            )
                        }
                    }
                    else -> {
                        items(uiState.availablePlants, key = { it.id }) { plant ->
                            PlantCatalogRow(
                                plant = plant,
                                isInternal = uiState.isInternalCatalogMode,
                                onAdd = { onSelectPlant(plant) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlantCatalogRow(
    plant: PlantItem,
    isInternal: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp)
            .testTag("catalog_card_${plant.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Foto tanaman
        Surface(
            shape = RoundedCornerShape(AppCornerRadius),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(64.dp)
        ) {
            val photoRes = plant.realPhotoResId
            if (!plant.imageUrl.isNullOrBlank()) {
                coil.compose.AsyncImage(
                    model = plant.imageUrl,
                    contentDescription = plant.commonName,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
            } else if (photoRes != null) {
                Image(
                    painter = painterResource(id = photoRes),
                    contentDescription = plant.commonName,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
            } else {
                Image(
                    painter = painterResource(id = plant.drawableResId),
                    contentDescription = plant.commonName,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = plant.commonName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                // Lencana stok atau sourcing
                if (isInternal) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        )
                    ) {
                        Text(
                            text = "Stok ${plant.currentStock}",
                            style = com.snsnursery.landscapein.ui.theme.StudioMonoStyle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "Perlu harga admin",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = plant.botanicalName,
                fontSize = 11.sp,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Harga pasti dari daftar resmi, tanpa karangan
            if (isInternal) {
                Text(
                    text = "Rp ${String.format("%,d", plant.priceIdr)} / unit",
                    style = com.snsnursery.landscapein.ui.theme.StudioMonoStyle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = "Menunggu penawaran admin",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = plant.sampleCalculationTip,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 13.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            CareBadgesRow(plant = plant)
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Tombol tambah
        Button(
            onClick = onAdd,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .size(38.dp)
                .testTag("add_plant_btn_${plant.id}")
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = "Tambahkan ${plant.commonName}",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
