package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveRide
import com.example.data.PaymentMethod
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

@Composable
fun RoleSegmentedToggle(
    selected: UserRole,
    onSelect: (UserRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = PureWhite,
        border = BorderStroke(1.dp, BorderSlate),
        shadowElevation = 4.dp,
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            UserRole.entries.forEach { role ->
                val active = role == selected
                Surface(
                    onClick = { onSelect(role) },
                    shape = RoundedCornerShape(50),
                    color = if (active) AsphaltInk else Color.Transparent,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag(if (role == UserRole.PASSENGER) "role_toggle_passenger" else "role_toggle_driver"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = role.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            color = if (active) PureWhite else SlateText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BrandMarkChip(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = AsphaltInk,
        shadowElevation = 4.dp,
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(EmeraldPrimary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.TwoWheeler,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = "MotoYol",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                ),
                color = PureWhite,
            )
        }
    }
}

@Composable
fun TierOptionRow(
    tier: RideTier,
    fareTry: Int,
    etaMin: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) EmeraldSoft else PureWhite,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) EmeraldPrimary else BorderSlate,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tier_${tier.storageKey.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) EmeraldPrimary else SoftChipBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (tier == RideTier.MOTO_COURIER) Icons.Rounded.Inventory2 else Icons.Rounded.TwoWheeler,
                    contentDescription = null,
                    tint = if (selected) PureWhite else AsphaltInk,
                    modifier = Modifier.size(24.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = tier.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = AsphaltInk,
                    )
                    if (!tier.badge.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (tier == RideTier.MOTO_TAG) AmberSoft else SoftChipBg,
                        ) {
                            Text(
                                text = tier.badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (tier == RideTier.MOTO_TAG) AmberInk else SlateText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "$etaMin dk · ${tier.engineSpec}",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateText,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₺$fareTry",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = AsphaltInk,
                )
                Text(
                    text = if (selected) "Seçildi" else "Tahmini",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) EmeraldDark else SlateText,
                )
            }
        }
    }
}

@Composable
fun PaymentSelectorRow(
    selected: PaymentMethod,
    walletBalanceTry: Int,
    onSelect: (PaymentMethod) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PaymentMethod.entries.forEach { method ->
            val active = method == selected
            val icon = when (method) {
                PaymentMethod.CARD -> Icons.Rounded.CreditCard
                PaymentMethod.CASH -> Icons.Rounded.LocalAtm
                PaymentMethod.WALLET -> Icons.Rounded.AccountBalanceWallet
            }
            val label = if (method == PaymentMethod.WALLET) "₺$walletBalanceTry" else method.shortLabel
            Surface(
                onClick = { onSelect(method) },
                shape = RoundedCornerShape(12.dp),
                color = if (active) AsphaltInk else SoftChipBg,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("payment_${method.storageKey.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) EmeraldGlowColor else SlateText,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (active) PureWhite else AsphaltInk,
                    )
                }
            }
        }
    }
}

private val EmeraldGlowColor = com.example.ui.theme.EmeraldGlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafetyBottomSheet(
    activeRide: ActiveRide?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                            .clip(CircleShape)
                            .background(EmeraldSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = EmeraldDark,
                        )
                    }
                    Text(
                        text = "Güvenlik Merkezi",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AsphaltInk,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = SlateText)
                }
            }

            SafetyInfoTile(
                icon = Icons.Rounded.VerifiedUser,
                tint = EmeraldPrimary,
                title = "PIN ile Güvenli Biniş",
                subtitle = if (activeRide != null) {
                    "Aktif yolculuk PIN kodu: ${activeRide.pinCode} · Plaka: ${activeRide.plate}"
                } else {
                    "Her sürüşte benzersiz 4 haneli doğrulama kodu ve sürücü plaka eşleşmesi."
                },
            )
            SafetyInfoTile(
                icon = Icons.Rounded.Security,
                tint = SignalAmber,
                title = "Kask & Ekipman Standardı",
                subtitle = "Tüm MotoYol sürücüleri yolcu için hijyenik yedek kask bulundurur.",
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val text = if (activeRide != null) {
                        "MotoYol ile yoldayım! ${activeRide.pickup.name} → ${activeRide.dropoff.name} | Sürücü: ${activeRide.partnerName} (${activeRide.plate} - ${activeRide.vehicleModel}) | PIN: ${activeRide.pinCode}"
                    } else {
                        "MotoYol ile güvenli şehir içi motosiklet yolculuğunu kullanıyorum."
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Yolculuğu Paylaş"))
                },
                colors = ButtonDefaults.buttonColors(containerColor = AsphaltInk),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("safety_share_button"),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yolculuğu Yakınınla Paylaş", style = MaterialTheme.typography.labelLarge)
            }

            Button(
                onClick = {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))
                    context.startActivity(dialIntent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CoralAlert),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("safety_emergency_112_button"),
            ) {
                Icon(Icons.Rounded.Emergency, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("112 Acil Çağrı", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SafetyInfoTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SoftChipBg,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = AsphaltInk)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp), color = SlateText)
            }
        }
    }
}

@Composable
fun CompactActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    containerColor: Color = SoftChipBg,
    contentColor: Color = AsphaltInk,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, BorderSlate),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = contentColor)
        }
    }
}
