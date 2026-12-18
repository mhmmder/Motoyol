package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RideTier
import com.example.data.TripRecord
import com.example.data.TripStatus
import com.example.data.UserRole
import com.example.ui.theme.AsphaltInk
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.PorcelainBg
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateText
import com.example.ui.theme.SoftChipBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TripFilter(val label: String) {
    ALL("Tümü"),
    PASSENGER("Yolcu"),
    DRIVER("Sürücü"),
}

@Composable
fun TripsHistoryScreen(
    trips: List<TripRecord>,
    totalDriverEarningsTry: Int,
    onStartNewTrip: () -> Unit,
) {
    var filter by remember { mutableStateOf(TripFilter.ALL) }
    val dateFmt = remember { SimpleDateFormat("d MMM · HH:mm", Locale("tr", "TR")) }

    val visibleTrips = remember(trips, filter) {
        when (filter) {
            TripFilter.ALL -> trips
            TripFilter.PASSENGER -> trips.filter { it.role == UserRole.PASSENGER }
            TripFilter.DRIVER -> trips.filter { it.role == UserRole.DRIVER }
        }
    }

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
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Yolculuklarım",
                        style = MaterialTheme.typography.displayMedium,
                        color = AsphaltInk,
                    )
                    Text(
                        text = "${trips.size} kayıt · Sürücü kazancı ₺$totalDriverEarningsTry",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateText,
                    )
                }
            }

            // Filter Pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TripFilter.entries.forEach { f ->
                    val active = filter == f
                    Surface(
                        onClick = { filter = f },
                        shape = RoundedCornerShape(50),
                        color = if (active) AsphaltInk else PureWhite,
                        border = BorderStroke(1.dp, if (active) AsphaltInk else BorderSlate),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("trips_filter_${f.name.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = f.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) PureWhite else SlateText,
                            )
                        }
                    }
                }
            }
        }

        if (visibleTrips.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(EmeraldSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    Text(
                        text = "Henüz yolculuk kaydın yok",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AsphaltInk,
                    )
                    Text(
                        text = "Haritadan bir MotoTAG çağırabilir veya Sürücü moduna geçip ilk çağrını kabul edebilirsin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateText,
                        textAlign = TextAlign.Center,
                    )
                    Button(
                        onClick = onStartNewTrip,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 50.dp),
                    ) {
                        Text("Haritaya Git", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleTrips, key = { it.id }) { trip ->
                    TripReceiptCard(
                        trip = trip,
                        formattedDate = dateFmt.format(Date(trip.timestampMs)),
                    )
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun TripReceiptCard(
    trip: TripRecord,
    formattedDate: String,
) {
    val isCancelled = trip.status == TripStatus.CANCELLED
    val isDriver = trip.role == UserRole.DRIVER
    val amountText = when {
        isCancelled -> "₺0"
        isDriver -> "+₺${trip.fareTry}"
        else -> "₺${trip.fareTry + trip.tipTry}"
    }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDriver) AsphaltInk else EmeraldSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (trip.tier == RideTier.MOTO_COURIER) Icons.Rounded.Inventory2 else Icons.Rounded.TwoWheeler,
                            contentDescription = null,
                            tint = if (isDriver) PureWhite else EmeraldDark,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "${trip.tier.title} · ${if (isDriver) "Sürücü" else "Yolcu"}",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                            color = AsphaltInk,
                        )
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateText,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = amountText,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = when {
                            isCancelled -> SlateText
                            isDriver -> EmeraldDark
                            else -> AsphaltInk
                        },
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isCancelled) CoralSoft else EmeraldSoft,
                    ) {
                        Text(
                            text = trip.status.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isCancelled) CoralAlert else EmeraldDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(trip.pickupName, style = MaterialTheme.typography.titleMedium, color = AsphaltInk)
                Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                Text(trip.dropoffName, style = MaterialTheme.typography.titleMedium, color = AsphaltInk)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${trip.partnerName} · ${trip.plate} · ${trip.distanceKm} km · ${trip.durationMin} dk",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = SlateText,
                )
                if (!isCancelled && trip.rating > 0) {
                    Surface(shape = RoundedCornerShape(6.dp), color = SoftChipBg) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = SignalAmber, modifier = Modifier.size(12.dp))
                            Text(trip.rating.toString(), style = MaterialTheme.typography.labelSmall, color = AsphaltInk)
                        }
                    }
                }
            }
        }
    }
}
