package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MapDistrict
import com.example.data.PlaceKind
import com.example.data.SavedPlace
import com.example.data.TurkeyCatalog
import com.example.ui.theme.AsphaltInk
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftChipBg

private val REGIONS = listOf("Tümü", "Marmara", "Ege", "Akdeniz", "İç Anadolu", "Karadeniz", "Doğu Anadolu", "Güneydoğu")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DestinationPickerSheet(
    selectingForPickup: Boolean,
    pickup: MapDistrict,
    dropoff: MapDistrict,
    savedPlaces: List<SavedPlace>,
    onSelectDistrict: (MapDistrict, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("Tümü") }
    var forPickup by remember(selectingForPickup) { mutableStateOf(selectingForPickup) }

    val filtered = remember(query, selectedRegion) {
        val q = query.trim().lowercase()
        TurkeyCatalog.districts.filter { city ->
            val matchesRegion = selectedRegion == "Tümü" || city.side == selectedRegion
            val matchesQuery = q.isEmpty() ||
                city.name.lowercase().contains(q) ||
                city.area.lowercase().contains(q) ||
                city.side.lowercase().contains(q) ||
                city.plateCode.contains(q)
            matchesRegion && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (forPickup) "Bulunduğun İli Seç" else "Nereye Gidelim?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AsphaltInk,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = SlateText)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Switch between Pickup / Dropoff inside sheet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { forPickup = true },
                    shape = RoundedCornerShape(12.dp),
                    color = if (forPickup) EmeraldSoft else SoftChipBg,
                    border = BorderStroke(if (forPickup) 2.dp else 1.dp, if (forPickup) EmeraldPrimary else BorderSlate),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("Biniş / Konum", style = MaterialTheme.typography.labelSmall, color = if (forPickup) EmeraldDark else SlateText)
                        Text(pickup.name, style = MaterialTheme.typography.labelLarge, color = AsphaltInk)
                    }
                }
                Surface(
                    onClick = { forPickup = false },
                    shape = RoundedCornerShape(12.dp),
                    color = if (!forPickup) EmeraldSoft else SoftChipBg,
                    border = BorderStroke(if (!forPickup) 2.dp else 1.dp, if (!forPickup) EmeraldPrimary else BorderSlate),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("Varış", style = MaterialTheme.typography.labelSmall, color = if (!forPickup) EmeraldDark else SlateText)
                        Text(dropoff.name, style = MaterialTheme.typography.labelLarge, color = AsphaltInk)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("İl, plaka (ör. 06, 35) veya bölge ara") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateText) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = BorderSlate,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("destination_search_input"),
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Region Filter Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                REGIONS.forEach { region ->
                    val active = selectedRegion == region
                    Surface(
                        onClick = { selectedRegion = region },
                        shape = RoundedCornerShape(50),
                        color = if (active) AsphaltInk else SoftChipBg,
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = region,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) PureWhite else SlateText,
                            )
                        }
                    }
                }
            }

            if (savedPlaces.isNotEmpty() && query.isBlank() && selectedRegion == "Tümü") {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    savedPlaces.take(3).forEach { place ->
                        val icon = when (place.kind) {
                            PlaceKind.HOME -> Icons.Rounded.Home
                            PlaceKind.WORK -> Icons.Rounded.Work
                            PlaceKind.FAVORITE -> Icons.Rounded.Favorite
                        }
                        CompactActionPill(
                            label = place.label,
                            icon = icon,
                            onClick = { onSelectDistrict(TurkeyCatalog.districtById(place.districtId), forPickup) },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it.id }) { city ->
                    val isSelected = (forPickup && city.id == pickup.id) || (!forPickup && city.id == dropoff.id)
                    Surface(
                        onClick = { onSelectDistrict(city, forPickup) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) EmeraldSoft else PureWhite,
                        border = BorderStroke(1.dp, if (isSelected) EmeraldPrimary else BorderSlate),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("district_${city.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) EmeraldPrimary else SoftChipBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (city.plateCode.isNotBlank()) {
                                    Text(
                                        text = city.plateCode,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) PureWhite else AsphaltInk,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = if (isSelected) PureWhite else AsphaltInk,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = city.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AsphaltInk,
                                )
                                Text(
                                    text = city.area,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = SlateText,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = SoftChipBg,
                            ) {
                                Text(
                                    text = city.side,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = SlateText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
