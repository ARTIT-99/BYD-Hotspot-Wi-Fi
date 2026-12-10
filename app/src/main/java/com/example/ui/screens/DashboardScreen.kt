package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.WifiTetheringOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.WifiProfileEntity
import com.example.system.DiLinkSystemSnapshot
import com.example.system.HotspotBand
import com.example.system.HotspotController
import com.example.system.HotspotUiState
import com.example.ui.components.AttoCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Atto3Theme
import com.example.ui.theme.MonoFontFamily

@Composable
fun DashboardScreen(
    isWideLayout: Boolean,
    isCompactLandscape: Boolean = false,
    hotspotState: HotspotUiState,
    hasHotspotPermission: Boolean,
    selectedBand: HotspotBand,
    connectedClientCount: Int,
    connectedClientIps: List<String>,
    isClientQuotaReached: Boolean,
    autoOffRemainingSeconds: Int,
    systemSnapshot: DiLinkSystemSnapshot,
    wifiProfiles: List<WifiProfileEntity>,
    onRequestHotspotPermission: () -> Unit,
    onToggleLocalHotspot: () -> Unit,
    onOpenSettings: () -> Unit,
    onShowProfileQr: (WifiProfileEntity) -> Unit,
    onRefreshStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val outerHorizontalPadding = if (isCompactLandscape) 14.dp else 20.dp
    val outerVerticalPadding = if (isCompactLandscape) 10.dp else 16.dp
    val sectionSpacing = if (isCompactLandscape) 10.dp else 16.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = outerHorizontalPadding, vertical = outerVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
    ) {
        HeroHotspotBanner(
            isCompactLandscape = isCompactLandscape,
            hotspotState = hotspotState,
            selectedBand = selectedBand,
            connectedClientCount = connectedClientCount,
            isClientQuotaReached = isClientQuotaReached,
            autoOffRemainingSeconds = autoOffRemainingSeconds,
            systemSnapshot = systemSnapshot,
            onRefreshStatus = onRefreshStatus,
            onOpenSettings = onOpenSettings
        )

        if (isWideLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(sectionSpacing),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(sectionSpacing)
                ) {
                    QuickHotspotControlCard(
                        isCompactLandscape = isCompactLandscape,
                        hotspotState = hotspotState,
                        hasHotspotPermission = hasHotspotPermission,
                        selectedBand = selectedBand,
                        connectedClientCount = connectedClientCount,
                        connectedClientIps = connectedClientIps,
                        isClientQuotaReached = isClientQuotaReached,
                        autoOffRemainingSeconds = autoOffRemainingSeconds,
                        onRequestPermission = onRequestHotspotPermission,
                        onToggleHotspot = onToggleLocalHotspot,
                        onOpenSettings = onOpenSettings
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(sectionSpacing)
                ) {
                    QuickSavedProfilesCard(
                        isCompactLandscape = isCompactLandscape,
                        wifiProfiles = wifiProfiles,
                        onShowProfileQr = onShowProfileQr
                    )
                }
            }
        } else {
            QuickHotspotControlCard(
                isCompactLandscape = false,
                hotspotState = hotspotState,
                hasHotspotPermission = hasHotspotPermission,
                selectedBand = selectedBand,
                connectedClientCount = connectedClientCount,
                connectedClientIps = connectedClientIps,
                isClientQuotaReached = isClientQuotaReached,
                autoOffRemainingSeconds = autoOffRemainingSeconds,
                onRequestPermission = onRequestHotspotPermission,
                onToggleHotspot = onToggleLocalHotspot,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.fillMaxWidth()
            )

            QuickSavedProfilesCard(
                isCompactLandscape = false,
                wifiProfiles = wifiProfiles,
                onShowProfileQr = onShowProfileQr
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroHotspotBanner(
    isCompactLandscape: Boolean,
    hotspotState: HotspotUiState,
    selectedBand: HotspotBand,
    connectedClientCount: Int,
    isClientQuotaReached: Boolean,
    autoOffRemainingSeconds: Int,
    systemSnapshot: DiLinkSystemSnapshot,
    onRefreshStatus: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val maxClients = HotspotController.MAX_CONNECTED_CLIENTS

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_atto3_banner),
                contentDescription = "ภาพประกอบรถ BYD ATTO 3 และการแชร์ Hotspot",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isCompactLandscape) 14.dp else 20.dp,
                        vertical = if (isCompactLandscape) 10.dp else 20.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BYD ATTO 3 • Hotspot",
                            style = if (isCompactLandscape) {
                                MaterialTheme.typography.titleLarge
                            } else {
                                MaterialTheme.typography.headlineMedium
                            },
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isCompactLandscape) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "เชื่อมต่อสูงสุด $maxClients เครื่อง • ปิดอัตโนมัติใน 20 นาทีเมื่อไม่มีผู้ใช้งาน",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = onRefreshStatus,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_status_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "รีเฟรชสถานะ"
                            )
                        }

                        // Gear-only icon at top-right to open Hotspot & QR Settings
                        FilledTonalIconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_settings_gear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "ตั้งค่า Hotspot และ QR Code"
                            )
                        }
                    }
                }

                val semantic = Atto3Theme.semanticColors
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 8.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 8.dp)
                ) {
                    val hotspotActive = hotspotState is HotspotUiState.Active
                    StatusPill(
                        label = if (hotspotActive) "Hotspot เปิดอยู่ (${selectedBand.shortBadge})" else "Hotspot ปิดอยู่",
                        icon = if (hotspotActive) Icons.Rounded.WifiTethering else Icons.Rounded.WifiTetheringOff,
                        containerColor = if (hotspotActive) semantic.emeraldContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (hotspotActive) semantic.onEmeraldContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        dotColor = if (hotspotActive) semantic.emeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    StatusPill(
                        label = if (isClientQuotaReached) {
                            "เชื่อมต่อ $connectedClientCount / $maxClients เครื่อง (เต็ม)"
                        } else {
                            "เชื่อมต่อ $connectedClientCount / $maxClients เครื่อง"
                        },
                        icon = if (isClientQuotaReached) Icons.Rounded.WarningAmber else Icons.Rounded.Devices,
                        containerColor = when {
                            isClientQuotaReached -> semantic.roseContainer
                            connectedClientCount > 0 -> semantic.emeraldContainer
                            else -> semantic.ceruleanContainer
                        },
                        contentColor = when {
                            isClientQuotaReached -> semantic.onRoseContainer
                            connectedClientCount > 0 -> semantic.onEmeraldContainer
                            else -> semantic.onCeruleanContainer
                        },
                        dotColor = when {
                            isClientQuotaReached -> semantic.roseAccent
                            connectedClientCount > 0 -> semantic.emeraldAccent
                            else -> semantic.ceruleanAccent
                        }
                    )

                    if (hotspotActive && connectedClientCount == 0) {
                        StatusPill(
                            label = "ปิดอัตโนมัติ ${HotspotController.formatCountdown(autoOffRemainingSeconds)}",
                            icon = Icons.Rounded.Timer,
                            containerColor = semantic.amberContainer,
                            contentColor = semantic.onAmberContainer,
                            dotColor = semantic.amberAccent
                        )
                    }

                    StatusPill(
                        label = systemSnapshot.activeTransportSummary,
                        icon = Icons.Rounded.Lan,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        dotColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickHotspotControlCard(
    isCompactLandscape: Boolean,
    hotspotState: HotspotUiState,
    hasHotspotPermission: Boolean,
    selectedBand: HotspotBand,
    connectedClientCount: Int,
    connectedClientIps: List<String>,
    isClientQuotaReached: Boolean,
    autoOffRemainingSeconds: Int,
    onRequestPermission: () -> Unit,
    onToggleHotspot: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val maxClients = HotspotController.MAX_CONNECTED_CLIENTS
    val isActive = hotspotState is HotspotUiState.Active
    val isStarting = hotspotState is HotspotUiState.Starting

    AttoCard(
        modifier = modifier,
        contentPadding = if (isCompactLandscape) 12.dp else 20.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ควบคุม Hotspot ด่วน",
                    style = if (isCompactLandscape) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isCompactLandscape) {
                    Text(
                        text = "ย่าน ${selectedBand.title} • จำกัดสูงสุด $maxClients เครื่อง",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("card_settings_gear_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "ตั้งค่าและดู QR Code",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 14.dp))

        val semantic = Atto3Theme.semanticColors
        if (!hasHotspotPermission) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = semantic.amberContainer,
                border = BorderStroke(1.dp, semantic.amberAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(if (isCompactLandscape) 8.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = semantic.amberAccent
                    )
                    Text(
                        text = "ต้องอนุญาตสิทธิ์ตำแหน่ง/Wi-Fi ก่อนเปิด Hotspot",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.onAmberContainer,
                        maxLines = if (isCompactLandscape) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 12.dp))
        }

        Button(
            onClick = {
                if (!hasHotspotPermission) onRequestPermission() else onToggleHotspot()
            },
            enabled = !isStarting,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isActive) semantic.roseAccent else MaterialTheme.colorScheme.primary,
                contentColor = if (isActive) Color.White else MaterialTheme.colorScheme.onPrimary
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (isCompactLandscape) 48.dp else 56.dp)
                .testTag("quick_toggle_hotspot_button")
        ) {
            if (isStarting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("กำลังเปิด Hotspot…", style = MaterialTheme.typography.titleMedium)
            } else if (!hasHotspotPermission) {
                Icon(imageVector = Icons.Rounded.LockOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("อนุญาตสิทธิ์เพื่อเปิด Hotspot", style = MaterialTheme.typography.titleMedium)
            } else if (isActive) {
                Icon(imageVector = Icons.Rounded.PowerSettingsNew, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ปิดการแชร์ Hotspot", style = MaterialTheme.typography.titleMedium)
            } else {
                Icon(imageVector = Icons.Rounded.WifiTethering, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("เปิดแชร์ Hotspot (${selectedBand.shortBadge})", style = MaterialTheme.typography.titleMedium)
            }
        }

        if (hotspotState is HotspotUiState.Error) {
            Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 12.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = semantic.roseContainer,
                border = BorderStroke(1.dp, semantic.roseAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = hotspotState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.onRoseContainer,
                    modifier = Modifier.padding(if (isCompactLandscape) 8.dp else 12.dp),
                    maxLines = if (isCompactLandscape) 2 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isActive) {
            Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 14.dp))
            QuotaAndCountdownBanner(
                connectedClientCount = connectedClientCount,
                connectedClientIps = connectedClientIps,
                isClientQuotaReached = isClientQuotaReached,
                autoOffRemainingSeconds = autoOffRemainingSeconds,
                isCompact = isCompactLandscape
            )
        }
    }
}

@Composable
private fun QuickSavedProfilesCard(
    isCompactLandscape: Boolean,
    wifiProfiles: List<WifiProfileEntity>,
    onShowProfileQr: (WifiProfileEntity) -> Unit
) {
    AttoCard(contentPadding = if (isCompactLandscape) 12.dp else 20.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Wifi,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "โปรไฟล์ Hotspot ที่บันทึกไว้",
                    style = if (isCompactLandscape) {
                        MaterialTheme.typography.titleMedium
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isCompactLandscape) {
                    Text(
                        text = "แตะเพื่อเปิด QR Code แชร์สัญญาณ Wi-Fi ให้ผู้โดยสารสแกนได้ทันที",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 12.dp))

        if (wifiProfiles.isEmpty()) {
            Text(
                text = "ยังไม่มีโปรไฟล์ Hotspot เพิ่มได้ที่แท็บ \"โปรไฟล์ Wi-Fi\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val visibleProfiles = wifiProfiles.take(if (isCompactLandscape) 2 else 3)
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 8.dp else 10.dp)) {
                visibleProfiles.forEach { profile ->
                    Surface(
                        onClick = { onShowProfileQr(profile) },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = if (isCompactLandscape) 48.dp else 56.dp)
                            .testTag("quick_profile_card_${profile.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (isCompactLandscape) 10.dp else 14.dp,
                                    vertical = if (isCompactLandscape) 8.dp else 12.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profile.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (profile.isDefault) {
                                        val semantic = Atto3Theme.semanticColors
                                        StatusPill(
                                            label = "หลัก",
                                            icon = Icons.Rounded.Wifi,
                                            containerColor = semantic.ceruleanContainer,
                                            contentColor = semantic.onCeruleanContainer
                                        )
                                    }
                                }
                                Text(
                                    text = "SSID: ${profile.ssid}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = MonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "เปิด QR",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
