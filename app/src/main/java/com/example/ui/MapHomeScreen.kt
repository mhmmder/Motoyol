package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.ActiveRide
import com.example.data.IncomingRequest
import com.example.data.IstanbulCatalog
import com.example.data.PlaceKind
import com.example.data.RidePhase
import com.example.data.RideTier
import com.example.data.UserRole
import com.example.ui.theme.AmberInk
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.AsphaltInk
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftChipBg
import com.example.vm.MotoUiState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlin.math.roundToInt

@Composable
fun MapHomeScreen(
    state: MotoUiState,
    onSwitchRole: (UserRole) -> Unit,
    onMapTap: (Float, Float) -> Unit,
    onOpenDestination: (Boolean) -> Unit,
    onSwapEndpoints: () -> Unit,
    onApplySavedPlace: (com.example.data.SavedPlace) -> Unit,
    onSelectTier: (RideTier) -> Unit,
    onSelectPayment: (com.example.data.PaymentMethod) -> Unit,
    onPackageNoteChange: (String) -> Unit,
    onRequestRide: () -> Unit,
    onCancelRide: () -> Unit,
    onSelectRating: (Int) -> Unit,
    onSelectTip: (Int) -> Unit,
    onToggleTag: (String) -> Unit,
    onFinishCompleted: () -> Unit,
    onToggleDriverOnline: () -> Unit,
    onAcceptRequest: () -> Unit,
    onDeclineRequest: () -> Unit,
    onDriverAdvance: () -> Unit,
    onOpenSafety: () -> Unit,
    onApplyGps: (Double, Double) -> Unit,
    onGpsNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    val fusedClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }

    @SuppressLint("MissingPermission")
    fun fetchLastLocation() {
        fusedClient.lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    onApplyGps(loc.latitude, loc.longitude)
                } else {
                    fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                        .addOnSuccessListener { fresh ->
                            if (fresh != null) {
                                onApplyGps(fresh.latitude, fresh.longitude)
                            } else {
                                onGpsNotice("GPS sinyali alınamadı, listeden ilini seçebilirsin.")
                            }
                        }
                        .addOnFailureListener {
                            onGpsNotice("Konum alınamadı, listeden ilini seçebilirsin.")
                        }
                }
            }
            .addOnFailureListener {
                onGpsNotice("Konum alınamadı, haritadan dokunarak seçebilirsin.")
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            fetchLastLocation()
        } else {
            onGpsNotice("Konum izni verilmedi. Semti manuel seçebilirsin.")
        }
    }

    val isDriverMode = state.profile.preferredRole == UserRole.DRIVER
    val activeRide = state.activeRide

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed live interactive All-Turkey map
        TurkeyMapCanvas(
            pickup = state.incomingRequest?.pickup ?: state.pickup,
            dropoff = state.incomingRequest?.dropoff ?: state.dropoff,
            nearbyDrivers = state.nearbyDrivers,
            activeRide = activeRide,
            userGpsLatLng = state.userGpsLatLng,
            showRoutePreview = !isDriverMode || state.incomingRequest != null || activeRide != null,
            onMapTap = onMapTap,
            modifier = Modifier.fillMaxSize(),
        )

        // Floating Top Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandMarkChip()
                RoleSegmentedToggle(
                    selected = state.profile.preferredRole,
                    onSelect = onSwitchRole,
                )
            }

            // Quick status toast banner
            AnimatedVisibility(visible = !state.statusBanner.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AsphaltInk.copy(alpha = 0.92f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = state.statusBanner.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }

        // Right-side floating GPS & Safety buttons
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = {
                    val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPerm) {
                        fetchLastLocation()
                    } else {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                shape = CircleShape,
                color = PureWhite,
                border = BorderStroke(1.dp, BorderSlate),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("gps_locate_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Konumumu Bul",
                        tint = EmeraldDark,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Surface(
                onClick = onOpenSafety,
                shape = CircleShape,
                color = PureWhite,
                border = BorderStroke(1.dp, BorderSlate),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("safety_open_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = "Güvenlik Merkezi",
                        tint = AsphaltInk,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        // Bottom Interactive Card
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp),
        ) {
            when {
                activeRide != null && activeRide.phase == RidePhase.COMPLETED -> {
                    CompletedRideSheet(
                        ride = activeRide,
                        onSelectRating = onSelectRating,
                        onSelectTip = onSelectTip,
                        onToggleTag = onToggleTag,
                        onFinish = onFinishCompleted,
                    )
                }

                activeRide != null && activeRide.role == UserRole.DRIVER -> {
                    DriverActiveTripSheet(
                        ride = activeRide,
                        onAdvance = onDriverAdvance,
                        onOpenSafety = onOpenSafety,
                        onCancel = onCancelRide,
                    )
                }

                activeRide != null -> {
                    PassengerActiveRideSheet(
                        ride = activeRide,
                        onOpenSafety = onOpenSafety,
                        onCancel = onCancelRide,
                    )
                }

                isDriverMode -> {
                    DriverConsoleSheet(
                        online = state.driverOnline,
                        earningsTry = state.profile.driverEarningsTry,
                        completedTrips = state.profile.driverTrips,
                        ratingAvg = state.profile.ratingAvg,
                        vehicleModel = state.profile.vehicleModel,
                        vehiclePlate = state.profile.vehiclePlate,
                        incomingRequest = state.incomingRequest,
                        onToggleOnline = onToggleDriverOnline,
                        onAccept = onAcceptRequest,
                        onDecline = onDeclineRequest,
                    )
                }

                else -> {
                    PassengerBookingSheet(
                        state = state,
                        onOpenDestination = onOpenDestination,
                        onSwapEndpoints = onSwapEndpoints,
                        onApplySavedPlace = onApplySavedPlace,
                        onSelectTier = onSelectTier,
                        onSelectPayment = onSelectPayment,
                        onPackageNoteChange = onPackageNoteChange,
                        onRequestRide = onRequestRide,
                    )
                }
            }
        }
    }
}

@Composable
private fun PassengerBookingSheet(
    state: MotoUiState,
    onOpenDestination: (Boolean) -> Unit,
    onSwapEndpoints: () -> Unit,
    onApplySavedPlace: (com.example.data.SavedPlace) -> Unit,
    onSelectTier: (RideTier) -> Unit,
    onSelectPayment: (com.example.data.PaymentMethod) -> Unit,
    onPackageNoteChange: (String) -> Unit,
    onRequestRide: () -> Unit,
) {
    val selectedFare = state.fareFor(state.selectedTier)

    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = PureWhite,
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Drag handle visual + nearest ETA tag
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(BorderSlate),
                )
            }

            // Route Summary Bar ("Nereye gidelim?")
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SoftChipBg,
                border = BorderStroke(1.dp, BorderSlate),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenDestination(true) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary),
                            )
                            Text(
                                text = state.pickup.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = AsphaltInk,
                            )
                            Text(
                                text = "· ${state.nearestDriverEtaMin} dk yakında",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldDark,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(BorderSlate),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenDestination(false) }
                                .padding(vertical = 4.dp)
                                .testTag("dropoff_selector_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = AsphaltInk,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = state.dropoff.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                color = AsphaltInk,
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = "${state.estimatedDistanceKm} km",
                                style = MaterialTheme.typography.labelMedium,
                                color = SlateText,
                            )
                        }
                    }

                    Surface(
                        onClick = onSwapEndpoints,
                        shape = CircleShape,
                        color = PureWhite,
                        border = BorderStroke(1.dp, BorderSlate),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("swap_endpoints_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Yönleri Değiştir",
                                tint = AsphaltInk,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Saved Quick Address Chips (Ev / İş / Favori)
            if (state.profile.savedPlaces.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.profile.savedPlaces.take(3).forEach { place ->
                        val icon = when (place.kind) {
                            PlaceKind.HOME -> Icons.Rounded.Home
                            PlaceKind.WORK -> Icons.Rounded.Work
                            PlaceKind.FAVORITE -> Icons.Rounded.Favorite
                        }
                        CompactActionPill(
                            label = "${place.label}: ${IstanbulCatalog.districtById(place.districtId).name}",
                            icon = icon,
                            onClick = { onApplySavedPlace(place) },
                        )
                    }
                }
            }

            // Motorcycle Tiers
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                RideTier.entries.forEach { tier ->
                    TierOptionRow(
                        tier = tier,
                        fareTry = state.fareFor(tier),
                        etaMin = state.etaFor(tier),
                        selected = tier == state.selectedTier,
                        onClick = { onSelectTier(tier) },
                    )
                }
            }

            if (state.selectedTier == RideTier.MOTO_COURIER) {
                OutlinedTextField(
                    value = state.packageNote,
                    onValueChange = onPackageNoteChange,
                    placeholder = { Text("Kurye notu (ör. zarf, daire 4)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = BorderSlate,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Payment Method Row
            PaymentSelectorRow(
                selected = state.selectedPayment,
                walletBalanceTry = state.profile.walletBalanceTry,
                onSelect = onSelectPayment,
            )

            // Primary Request CTA
            Button(
                onClick = onRequestRide,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("call_driver_button"),
            ) {
                Icon(Icons.Rounded.TwoWheeler, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                val ctaPrefix = if (state.selectedTier == RideTier.MOTO_COURIER) "Kurye Çağır" else "${state.selectedTier.title} Çağır"
                Text(
                    text = "$ctaPrefix · ₺$selectedFare",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                )
            }
        }
    }
}

@Composable
private fun PassengerActiveRideSheet(
    ride: ActiveRide,
    onOpenSafety: () -> Unit,
    onCancel: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = PureWhite,
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (ride.phase == RidePhase.SEARCHING) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CircularProgressIndicator(color = EmeraldPrimary, modifier = Modifier.size(34.dp), strokeWidth = 3.5.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "En yakın sürücü aranıyor...",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp),
                            color = AsphaltInk,
                        )
                        Text(
                            text = "${ride.pickup.name} → ${ride.dropoff.name} · ${ride.tier.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateText,
                        )
                    }
                }
                LinearProgressIndicator(
                    color = EmeraldPrimary,
                    trackColor = EmeraldSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                )
            } else {
                val isArriving = ride.phase == RidePhase.ARRIVING
                val minsLeft = if (isArriving) {
                    ((1f - ride.progress) * 4f).roundToInt().coerceAtLeast(1)
                } else {
                    ((1f - ride.progress) * ride.durationMin).roundToInt().coerceAtLeast(1)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (isArriving) "Sürücü yolda · $minsLeft dk" else "Varışa $minsLeft dk",
                            style = MaterialTheme.typography.headlineMedium,
                            color = AsphaltInk,
                        )
                        Text(
                            text = if (isArriving) "PIN kodunu sürücüyle paylaş" else "${ride.dropoff.name} hedefine gidiliyor",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateText,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberSoft,
                        border = BorderStroke(1.dp, SignalAmber),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("PIN", style = MaterialTheme.typography.labelSmall, color = AmberInk)
                            Text(
                                text = ride.pinCode,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = AsphaltInk,
                            )
                        }
                    }
                }

                LinearProgressIndicator(
                    progress = { ride.progress.coerceIn(0.05f, 1f) },
                    color = if (isArriving) SignalAmber else EmeraldPrimary,
                    trackColor = SoftChipBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                )

                // Driver & Bike Info Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SoftChipBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(AsphaltInk),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = ride.partnerName.take(1),
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ride.partnerName,
                                style = MaterialTheme.typography.titleMedium,
                                color = AsphaltInk,
                            )
                            Text(
                                text = "${ride.vehicleModel} · Yedek kask hazır",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = SlateText,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${ride.partnerRating} (${ride.partnerTrips} sürüş)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AsphaltInk,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PureWhite,
                            border = BorderStroke(1.5.dp, AsphaltInk),
                        ) {
                            Text(
                                text = ride.plate,
                                style = MaterialTheme.typography.labelLarge,
                                color = AsphaltInk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onOpenSafety,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = AsphaltInk, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Güvenlik", color = AsphaltInk)
                }
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CoralAlert),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .testTag("cancel_ride_button"),
                ) {
                    Text("İptal Et", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun DriverConsoleSheet(
    online: Boolean,
    earningsTry: Int,
    completedTrips: Int,
    ratingAvg: Double,
    vehicleModel: String,
    vehiclePlate: String,
    incomingRequest: IncomingRequest?,
    onToggleOnline: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = PureWhite,
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (incomingRequest != null) {
                // High-contrast Incoming Ride Request Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AsphaltInk,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(shape = RoundedCornerShape(8.dp), color = EmeraldPrimary) {
                                Text(
                                    text = "${incomingRequest.tier.title} · ${incomingRequest.secondsLeft} sn",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = "+₺${incomingRequest.netPayoutTry}",
                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 24.sp),
                                color = SignalAmber,
                            )
                        }

                        Text(
                            text = "${incomingRequest.pickup.name} → ${incomingRequest.dropoff.name}",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                        )
                        Text(
                            text = "${incomingRequest.passengerName} (★ ${incomingRequest.passengerRating}) · ${incomingRequest.distanceKm} km · ${incomingRequest.durationMin} dk · ${incomingRequest.paymentMethod.shortLabel}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = PureWhite.copy(alpha = 0.8f),
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onDecline,
                                border = BorderStroke(1.dp, CoralSoft.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                            ) {
                                Text("Pas Geç", color = PureWhite)
                            }
                            Button(
                                onClick = onAccept,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 50.dp)
                                    .testTag("accept_ride_button"),
                            ) {
                                Text("Kabul Et", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            }
                        }
                    }
                }
            } else {
                // Daily earnings strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (online) "Çevrimiçisin" else "Sürücü Modu",
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (online) EmeraldDark else AsphaltInk,
                        )
                        Text(
                            text = "$vehicleModel · $vehiclePlate",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateText,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (online) EmeraldSoft else SoftChipBg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(16.dp))
                            Text(String.format("%.1f", ratingAvg), style = MaterialTheme.typography.labelLarge, color = AsphaltInk)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DriverStatTile(label = "Kazanç", value = "₺$earningsTry", modifier = Modifier.weight(1f))
                    DriverStatTile(label = "Tamamlanan", value = "$completedTrips sürüş", modifier = Modifier.weight(1f))
                }

                if (online) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = "Bölgedeki yeni yolculuk çağrıları dinleniyor...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldDark,
                        )
                    }
                }

                Button(
                    onClick = onToggleOnline,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (online) CoralAlert else EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("driver_online_toggle"),
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (online) "Çevrimdışı Ol" else "Çevrimiçi Ol ve Çağrı Al",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = SoftChipBg, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SlateText)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = AsphaltInk)
        }
    }
}

@Composable
private fun DriverActiveTripSheet(
    ride: ActiveRide,
    onAdvance: () -> Unit,
    onOpenSafety: () -> Unit,
    onCancel: () -> Unit,
) {
    val isArriving = ride.phase == RidePhase.ARRIVING
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = PureWhite,
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (isArriving) "Yolcuya Git: ${ride.pickup.name}" else "Hedef: ${ride.dropoff.name}",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp),
                        color = AsphaltInk,
                    )
                    Text(
                        text = "${ride.partnerName} · ${ride.tier.title} · +₺${ride.fareTry}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateText,
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = EmeraldSoft) {
                    Text(
                        text = "PIN ${ride.pinCode}",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Button(
                onClick = onAdvance,
                colors = ButtonDefaults.buttonColors(containerColor = if (isArriving) AsphaltInk else EmeraldPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("driver_advance_button"),
            ) {
                Icon(
                    imageVector = if (isArriving) Icons.Rounded.Navigation else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isArriving) "Yolcuyu Aldım · Başlat" else "Yolculuğu Tamamla (+₺${ride.fareTry})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenSafety,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("Güvenlik", color = AsphaltInk)
                }
                OutlinedButton(
                    onClick = onCancel,
                    border = BorderStroke(1.dp, CoralAlert),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("İptal")
                }
            }
        }
    }
}

@Composable
private fun CompletedRideSheet(
    ride: ActiveRide,
    onSelectRating: (Int) -> Unit,
    onSelectTip: (Int) -> Unit,
    onToggleTag: (String) -> Unit,
    onFinish: () -> Unit,
) {
    val isDriver = ride.role == UserRole.DRIVER
    val total = ride.fareTry + ride.selectedTipTry

    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = PureWhite,
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(EmeraldSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(32.dp))
            }

            Text(
                text = if (isDriver) "Sürüş Tamamlandı!" else "İyi Yolculuklar Dileriz!",
                style = MaterialTheme.typography.headlineMedium,
                color = AsphaltInk,
            )
            Text(
                text = "${ride.pickup.name} → ${ride.dropoff.name} · ${ride.distanceKm} km",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateText,
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SoftChipBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isDriver) "Net Kazanç" else "Toplam Tutar (${ride.paymentMethod.shortLabel})",
                        style = MaterialTheme.typography.titleMedium,
                        color = SlateText,
                    )
                    Text(
                        text = if (isDriver) "+₺${ride.fareTry}" else "₺$total",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = EmeraldDark,
                    )
                }
            }

            if (!isDriver) {
                // 1–5 Star rating
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (star in 1..5) {
                        val filled = star <= ride.selectedRating
                        Surface(
                            onClick = { onSelectRating(star) },
                            shape = CircleShape,
                            color = Color.Transparent,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "$star yıldız",
                                    tint = if (filled) SignalAmber else BorderSlate,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                    }
                }

                // Compliment tags
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IstanbulCatalog.complimentTags.take(3).forEach { tag ->
                        val active = tag in ride.selectedTags
                        Surface(
                            onClick = { onToggleTag(tag) },
                            shape = RoundedCornerShape(50),
                            color = if (active) EmeraldSoft else SoftChipBg,
                            border = BorderStroke(1.dp, if (active) EmeraldPrimary else BorderSlate),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) EmeraldDark else SlateText,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Optional tip chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(10, 20, 30).forEach { tip ->
                        val active = ride.selectedTipTry == tip
                        Surface(
                            onClick = { onSelectTip(tip) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) AsphaltInk else PureWhite,
                            border = BorderStroke(1.dp, if (active) AsphaltInk else BorderSlate),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "+₺$tip Bahşiş",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) PureWhite else AsphaltInk,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onFinish,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("finish_ride_button"),
            ) {
                Text(
                    text = if (isDriver) "Yeni Çağrı Bekle" else "Kaydet ve Yeni Yolculuk",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
            }
        }
    }
}
