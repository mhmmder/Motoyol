package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.IstanbulCatalog
import com.example.data.MotoProfile
import com.example.data.PlaceKind
import com.example.data.SavedPlace
import com.example.ui.theme.AsphaltInk
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.PorcelainBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftChipBg

@Composable
fun AccountScreen(
    profile: MotoProfile,
    isSignedIn: Boolean,
    isConnectingGoogle: Boolean,
    onConnectGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateVehicle: (String, String) -> Unit,
    onSavePlace: (String, String, String, PlaceKind) -> Unit,
    onDeletePlace: (String) -> Unit,
    onOpenSafety: () -> Unit,
) {
    var showVehicleDialog by remember { mutableStateOf(false) }
    var showAddPlaceDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PorcelainBg)
            .windowInsetsPadding(WindowInsets.statusBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Banner Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = AsphaltInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.5f),
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.motoyol_hero_orange_1797621529803),
                        contentDescription = "MotoYol Türkiye motosiklet illüstrasyonu",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, AsphaltInk.copy(alpha = 0.85f)),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                    ) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = PureWhite,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${String.format("%.1f", profile.ratingAvg)} · ${if (isSignedIn) "Bulut Hesabı Bağlı" else "Demo / Misafir Modu"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }

            // Stats Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ProfileStatBox(label = "Yolculuk", value = profile.totalTrips.toString(), modifier = Modifier.weight(1f))
                ProfileStatBox(label = "Sürüş", value = profile.driverTrips.toString(), modifier = Modifier.weight(1f))
                ProfileStatBox(label = "Cüzdan", value = "₺${profile.walletBalanceTry}", modifier = Modifier.weight(1f))
            }

            // Optional Google Cloud Sync Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, if (isSignedIn) EmeraldPrimary else BorderSlate),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isSignedIn) EmeraldSoft else SoftChipBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                                contentDescription = null,
                                tint = if (isSignedIn) EmeraldDark else AsphaltInk,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSignedIn) "Google Hesabı Bağlı" else "Bulut Yedekleme (İsteğe Bağlı)",
                                style = MaterialTheme.typography.titleMedium,
                                color = AsphaltInk,
                            )
                            Text(
                                text = if (isSignedIn) "Yolculuk geçmişin ve adreslerin bulutta korunuyor."
                                else "Giriş yapmadan kullanabilir veya Google ile eşitleyebilirsin.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = SlateText,
                            )
                        }
                    }

                    if (isSignedIn) {
                        OutlinedButton(
                            onClick = onSignOut,
                            border = BorderStroke(1.dp, CoralAlert),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("account_sign_out_button"),
                        ) {
                            Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Çıkış Yap (Misafir Moduna Dön)")
                        }
                    } else {
                        Button(
                            onClick = onConnectGoogle,
                            enabled = !isConnectingGoogle,
                            colors = ButtonDefaults.buttonColors(containerColor = AsphaltInk),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("account_google_link_button"),
                        ) {
                            if (isConnectingGoogle) {
                                CircularProgressIndicator(color = PureWhite, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Google Hesabını Bağla", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Driver Vehicle Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.TwoWheeler, contentDescription = null, tint = EmeraldDark)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sürücü Aracım", style = MaterialTheme.typography.labelSmall, color = SlateText)
                        Text(profile.vehicleModel, style = MaterialTheme.typography.titleMedium, color = AsphaltInk)
                        Text("Plaka: ${profile.vehiclePlate}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp), color = SlateText)
                    }
                    IconButton(
                        onClick = { showVehicleDialog = true },
                        modifier = Modifier.testTag("edit_vehicle_button"),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Aracı Düzenle", tint = AsphaltInk)
                    }
                }
            }

            // Saved Places Section
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Kayıtlı Adresler", style = MaterialTheme.typography.titleLarge, color = AsphaltInk)
                        CompactActionPill(
                            label = "Ekle",
                            icon = Icons.Rounded.AddLocationAlt,
                            onClick = { showAddPlaceDialog = true },
                            containerColor = EmeraldSoft,
                            contentColor = EmeraldDark,
                        )
                    }

                    profile.savedPlaces.forEach { place ->
                        SavedPlaceRow(place = place, onDelete = { onDeletePlace(place.id) })
                    }
                }
            }

            // Safety Center Shortcut
            Button(
                onClick = onOpenSafety,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Güvenlik Merkezi & 112", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showVehicleDialog) {
        var modelInput by remember { mutableStateOf(profile.vehicleModel) }
        var plateInput by remember { mutableStateOf(profile.vehiclePlate) }
        AlertDialog(
            onDismissRequest = { showVehicleDialog = false },
            containerColor = PureWhite,
            title = { Text("Sürücü Aracını Düzenle", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = modelInput,
                        onValueChange = { modelInput = it },
                        label = { Text("Motosiklet Modeli") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = plateInput,
                        onValueChange = { plateInput = it },
                        label = { Text("Plaka") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateVehicle(modelInput, plateInput)
                        showVehicleDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showVehicleDialog = false }) { Text("İptal") }
            },
        )
    }

    if (showAddPlaceDialog) {
        var labelInput by remember { mutableStateOf("") }
        var noteInput by remember { mutableStateOf("") }
        var selectedKind by remember { mutableStateOf(PlaceKind.FAVORITE) }
        var selectedDistrictId by remember { mutableStateOf(IstanbulCatalog.districts.first().id) }
        AlertDialog(
            onDismissRequest = { showAddPlaceDialog = false },
            containerColor = PureWhite,
            title = { Text("Adres Kaydet", style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlaceKind.entries.forEach { k ->
                            val active = selectedKind == k
                            Surface(
                                onClick = { selectedKind = k },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) EmeraldSoft else SoftChipBg,
                                border = BorderStroke(1.dp, if (active) EmeraldPrimary else BorderSlate),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(k.label, style = MaterialTheme.typography.labelMedium, color = AsphaltInk)
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = labelInput,
                        onValueChange = { labelInput = it },
                        label = { Text("Başlık (ör. Spor Salonu)") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Kısa Not (isteğe bağlı)") },
                        singleLine = true,
                    )
                    Text("Semt Seç", style = MaterialTheme.typography.labelSmall, color = SlateText)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("istanbul", "ankara", "izmir", "antalya").forEach { id ->
                            val d = IstanbulCatalog.districtById(id)
                            val active = selectedDistrictId == id
                            Surface(
                                onClick = { selectedDistrictId = id },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) AsphaltInk else SoftChipBg,
                                modifier = Modifier.heightIn(min = 40.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = d.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) PureWhite else AsphaltInk,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePlace(labelInput.ifBlank { selectedKind.label }, selectedDistrictId, noteInput, selectedKind)
                        showAddPlaceDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showAddPlaceDialog = false }) { Text("İptal") }
            },
        )
    }
}

@Composable
private fun ProfileStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = AsphaltInk)
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateText)
        }
    }
}

@Composable
private fun SavedPlaceRow(place: SavedPlace, onDelete: () -> Unit) {
    val icon = when (place.kind) {
        PlaceKind.HOME -> Icons.Rounded.Home
        PlaceKind.WORK -> Icons.Rounded.Work
        PlaceKind.FAVORITE -> Icons.Rounded.Favorite
    }
    val district = IstanbulCatalog.districtById(place.districtId)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SoftChipBg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("${place.label} · ${district.name}", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = AsphaltInk)
                if (place.addressNote.isNotBlank()) {
                    Text(place.addressNote, style = MaterialTheme.typography.labelSmall, color = SlateText)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Adresi Sil", tint = SlateText, modifier = Modifier.size(20.dp))
            }
        }
    }
}
