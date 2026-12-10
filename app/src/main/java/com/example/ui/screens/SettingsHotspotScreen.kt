package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WifiProfileEntity
import com.example.system.DiLinkSystemSnapshot
import com.example.system.HotspotBand
import com.example.system.HotspotController
import com.example.system.HotspotUiState
import com.example.system.InterfaceKind
import com.example.ui.components.AttoCard
import com.example.ui.components.MonoCopyBox
import com.example.ui.components.QrCodeFrame
import com.example.ui.components.StatusPill
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.Atto3Theme
import com.example.ui.theme.MonoFontFamily

@Composable
fun SettingsHotspotScreen(
    isWideLayout: Boolean,
    isCompactLandscape: Boolean = false,
    hotspotState: HotspotUiState,
    hotspotQrBitmap: Bitmap?,
    selectedBand: HotspotBand,
    systemSnapshot: DiLinkSystemSnapshot,
    defaultWifiProfile: WifiProfileEntity?,
    onBack: () -> Unit,
    onSelectBand: (HotspotBand) -> Unit,
    onShowProfileQr: (WifiProfileEntity) -> Unit,
    onOpenSystemHotspotSettings: () -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val outerHorizontalPadding = if (isCompactLandscape) 14.dp else 20.dp
    val outerVerticalPadding = if (isCompactLandscape) 8.dp else 16.dp
    val sectionSpacing = if (isCompactLandscape) 10.dp else 16.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = outerHorizontalPadding, vertical = outerVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
    ) {
        // Header with Back Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "ย้อนกลับไปหน้าหลัก"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ตั้งค่า Hotspot & QR Code",
                    style = if (isCompactLandscape) {
                        MaterialTheme.typography.titleLarge
                    } else {
                        MaterialTheme.typography.headlineMedium
                    },
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isCompactLandscape) {
                    Text(
                        text = "ดู QR Code แชร์ Wi-Fi เลือกย่าน 2.4G / 5G ตรวจสอบสถานะเครือข่ายไร้สาย & IP และตั้งค่า Hotspot ระบบ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (isWideLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(sectionSpacing),
                verticalAlignment = Alignment.Top
            ) {
                HotspotQrDetailsCard(
                    isCompactLandscape = isCompactLandscape,
                    hotspotState = hotspotState,
                    hotspotQrBitmap = hotspotQrBitmap,
                    primaryIp = systemSnapshot.primaryAdbIp,
                    defaultWifiProfile = defaultWifiProfile,
                    onShowProfileQr = onShowProfileQr,
                    onCopied = onCopied,
                    modifier = Modifier.weight(1f)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(sectionSpacing)
                ) {
                    HotspotPreferencesCard(
                        isCompactLandscape = isCompactLandscape,
                        selectedBand = selectedBand,
                        defaultWifiProfile = defaultWifiProfile,
                        onSelectBand = onSelectBand,
                        onShowProfileQr = onShowProfileQr,
                        onOpenSystemHotspotSettings = onOpenSystemHotspotSettings
                    )

                    HotspotNetworkInterfacesCard(
                        isCompactLandscape = isCompactLandscape,
                        systemSnapshot = systemSnapshot,
                        onCopied = onCopied
                    )
                }
            }
        } else {
            HotspotQrDetailsCard(
                isCompactLandscape = false,
                hotspotState = hotspotState,
                hotspotQrBitmap = hotspotQrBitmap,
                primaryIp = systemSnapshot.primaryAdbIp,
                defaultWifiProfile = defaultWifiProfile,
                onShowProfileQr = onShowProfileQr,
                onCopied = onCopied,
                modifier = Modifier.fillMaxWidth()
            )

            HotspotPreferencesCard(
                isCompactLandscape = false,
                selectedBand = selectedBand,
                defaultWifiProfile = defaultWifiProfile,
                onSelectBand = onSelectBand,
                onShowProfileQr = onShowProfileQr,
                onOpenSystemHotspotSettings = onOpenSystemHotspotSettings,
                modifier = Modifier.fillMaxWidth()
            )

            HotspotNetworkInterfacesCard(
                isCompactLandscape = false,
                systemSnapshot = systemSnapshot,
                onCopied = onCopied,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HotspotPreferencesCard(
    isCompactLandscape: Boolean,
    selectedBand: HotspotBand,
    defaultWifiProfile: WifiProfileEntity?,
    onSelectBand: (HotspotBand) -> Unit,
    onShowProfileQr: (WifiProfileEntity) -> Unit,
    onOpenSystemHotspotSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    AttoCard(
        modifier = modifier,
        contentPadding = if (isCompactLandscape) 12.dp else 20.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ตั้งค่าย่านความถี่ & ระบบ",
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
                        text = "เลือกย่านความถี่และเปิดการตั้งค่า Hotspot ของระบบ DiLink 3.0",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 16.dp))

        if (!isCompactLandscape) {
            Text(
                text = "เลือกย่านความถี่ Hotspot",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            HotspotBand.entries.forEachIndexed { index, band ->
                SegmentedButton(
                    selected = selectedBand == band,
                    onClick = { onSelectBand(band) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = HotspotBand.entries.size
                    ),
                    modifier = Modifier.testTag("select_band_${band.shortBadge.lowercase()}"),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.CellTower,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                ) {
                    Text(band.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (!isCompactLandscape) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = selectedBand.descriptionTh,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (defaultWifiProfile != null) {
                FilledTonalButton(
                    onClick = { onShowProfileQr(defaultWifiProfile) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("show_default_profile_qr_button"),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("QR หลัก", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            OutlinedButton(
                onClick = onOpenSystemHotspotSettings,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("open_system_hotspot_settings_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isCompactLandscape) "Hotspot ระบบ" else "ตั้งค่า Hotspot ระบบ",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HotspotQrDetailsCard(
    isCompactLandscape: Boolean,
    hotspotState: HotspotUiState,
    hotspotQrBitmap: Bitmap?,
    primaryIp: String?,
    defaultWifiProfile: WifiProfileEntity?,
    onShowProfileQr: (WifiProfileEntity) -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    AttoCard(
        modifier = modifier,
        contentPadding = if (isCompactLandscape) 12.dp else 20.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.QrCode2,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "QR Code & ข้อมูลเชื่อมต่อ Wi-Fi",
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
                        text = "สแกนหรือคัดลอกชื่อ Wi-Fi และรหัสผ่านของรถได้จากหน้านี้",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 16.dp))

        val active = hotspotState as? HotspotUiState.Active
        if (active != null) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (isCompactLandscape) {
                    val landscapeQrSize = (maxWidth * 0.34f).coerceIn(120.dp, 148.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        QrCodeFrame(
                            bitmap = hotspotQrBitmap,
                            contentDescription = "QR Code สำหรับเชื่อมต่อ Wi-Fi ${active.ssid}",
                            qrSize = landscapeQrSize,
                            framePadding = 8.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MonoCopyBox(
                                label = "ชื่อ Wi-Fi (SSID)",
                                value = active.ssid,
                                testTag = "copy_hotspot_ssid_button",
                                onCopy = {
                                    copyTextToClipboard(context, "SSID", active.ssid)
                                    onCopied("SSID")
                                }
                            )
                            if (active.passphrase.isNotBlank()) {
                                MonoCopyBox(
                                    label = "รหัสผ่าน Hotspot",
                                    value = active.passphrase,
                                    testTag = "copy_hotspot_password_button",
                                    onCopy = {
                                        copyTextToClipboard(context, "Password", active.passphrase)
                                        onCopied("รหัสผ่าน Hotspot")
                                    }
                                )
                            }
                            MonoCopyBox(
                                label = "IP เครื่องรถ (Gateway)",
                                value = primaryIp ?: "192.168.43.1",
                                testTag = "copy_hotspot_ip_button",
                                onCopy = {
                                    val ip = primaryIp ?: "192.168.43.1"
                                    copyTextToClipboard(context, "IP", ip)
                                    onCopied("IP $ip")
                                }
                            )
                        }
                    }
                } else {
                    val portraitQrSize = (maxWidth * 0.46f).coerceIn(136.dp, 164.dp)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QrCodeFrame(
                            bitmap = hotspotQrBitmap,
                            contentDescription = "QR Code สำหรับเชื่อมต่อ Wi-Fi ${active.ssid}",
                            qrSize = portraitQrSize,
                            framePadding = 10.dp
                        )

                        Text(
                            text = "สแกนด้วยกล้องมือถือเพื่อเชื่อมต่อ Wi-Fi",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        MonoCopyBox(
                            label = "ชื่อ Wi-Fi (SSID)",
                            value = active.ssid,
                            testTag = "copy_hotspot_ssid_button",
                            onCopy = {
                                copyTextToClipboard(context, "SSID", active.ssid)
                                onCopied("SSID")
                            }
                        )

                        if (active.passphrase.isNotBlank()) {
                            MonoCopyBox(
                                label = "รหัสผ่าน Hotspot",
                                value = active.passphrase,
                                testTag = "copy_hotspot_password_button",
                                onCopy = {
                                    copyTextToClipboard(context, "Password", active.passphrase)
                                    onCopied("รหัสผ่าน Hotspot")
                                }
                            )
                        }

                        MonoCopyBox(
                            label = "IP เครื่องรถ (Hotspot Gateway)",
                            value = primaryIp ?: "192.168.43.1",
                            testTag = "copy_hotspot_ip_button",
                            onCopy = {
                                val ip = primaryIp ?: "192.168.43.1"
                                copyTextToClipboard(context, "IP", ip)
                                onCopied("IP $ip")
                            }
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(if (isCompactLandscape) 14.dp else 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(if (isCompactLandscape) 34.dp else 48.dp)
                    )
                    Text(
                        text = "ยังไม่ได้เปิด Hotspot ในตัว",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!isCompactLandscape) {
                        Text(
                            text = "กดเปิดแชร์ Hotspot จากหน้าหลักเพื่อสร้างรหัสผ่านและ QR Code สด หรือเปิด QR จากโปรไฟล์หลักที่บันทึกไว้",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (defaultWifiProfile != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        FilledTonalButton(
                            onClick = { onShowProfileQr(defaultWifiProfile) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "เปิด QR ของ ${defaultWifiProfile.ssid}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuotaAndCountdownBanner(
    connectedClientCount: Int,
    connectedClientIps: List<String>,
    isClientQuotaReached: Boolean,
    autoOffRemainingSeconds: Int,
    isCompact: Boolean = false
) {
    val maxClients = HotspotController.MAX_CONNECTED_CLIENTS
    val isConnected = connectedClientCount > 0
    val progress = (autoOffRemainingSeconds.toFloat() / HotspotController.AUTO_OFF_DURATION_SECONDS.toFloat())
        .coerceIn(0f, 1f)

    val semantic = Atto3Theme.semanticColors
    val containerColor = when {
        isClientQuotaReached -> semantic.roseContainer.copy(alpha = 0.85f)
        isConnected -> semantic.emeraldContainer.copy(alpha = 0.80f)
        else -> semantic.amberContainer.copy(alpha = 0.82f)
    }
    val borderColor = when {
        isClientQuotaReached -> semantic.roseAccent.copy(alpha = 0.45f)
        isConnected -> semantic.emeraldAccent.copy(alpha = 0.35f)
        else -> semantic.amberAccent.copy(alpha = 0.35f)
    }
    val contentColor = when {
        isClientQuotaReached -> semantic.onRoseContainer
        isConnected -> semantic.onEmeraldContainer
        else -> semantic.onAmberContainer
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auto_off_status_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (isCompact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when {
                            isClientQuotaReached -> Icons.Rounded.WarningAmber
                            isConnected -> Icons.Rounded.Devices
                            else -> Icons.Rounded.Timer
                        },
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(if (isCompact) 18.dp else 20.dp)
                    )
                    Text(
                        text = when {
                            isClientQuotaReached ->
                                "ครบโควตาสูงสุดแล้ว ($connectedClientCount / $maxClients เครื่อง)"
                            isConnected ->
                                "กำลังเชื่อมต่อ $connectedClientCount / $maxClients เครื่อง"
                            else ->
                                "ไม่มีอุปกรณ์เชื่อมต่อ (ปิดอัตโนมัติใน 20 นาที)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = if (isConnected) "$connectedClientCount / $maxClients" else HotspotController.formatCountdown(autoOffRemainingSeconds),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor
                )
            }

            if (isConnected) {
                if (connectedClientIps.isNotEmpty()) {
                    Text(
                        text = "อุปกรณ์ (${connectedClientIps.size}/$maxClients): ${connectedClientIps.joinToString(", ")}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                        color = contentColor,
                        maxLines = if (isCompact) 1 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isClientQuotaReached) {
                    Text(
                        text = "แจ้งเตือน: เชื่อมต่อครบขีดจำกัดสูงสุด 3 เครื่องแล้ว ไม่แนะนำให้เชื่อมต่อเพิ่ม",
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor,
                        maxLines = if (isCompact) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                LinearProgressIndicator(
                    progress = { progress },
                    color = semantic.amberAccent,
                    trackColor = semantic.amberAccent.copy(alpha = 0.22f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@Composable
private fun HotspotNetworkInterfacesCard(
    isCompactLandscape: Boolean,
    systemSnapshot: DiLinkSystemSnapshot,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semantic = Atto3Theme.semanticColors

    AttoCard(
        modifier = modifier,
        contentPadding = if (isCompactLandscape) 12.dp else 20.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Router,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "สถานะเครือข่ายไร้สาย & IP Hotspot",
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
                        text = "เลข IP ของอินเทอร์เฟซไร้สายที่กำลังใช้งานบนรถ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 12.dp))

        if (systemSnapshot.interfaces.isEmpty()) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(if (isCompactLandscape) 10.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lan,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isCompactLandscape) {
                            "ยังไม่มี IPv4 ไร้สายที่เชื่อมต่ออยู่"
                        } else {
                            "ยังไม่มี IPv4 ไร้สายที่เชื่อมต่ออยู่ กดเปิด Hotspot จากหน้าหลักเพื่อเริ่มกระจายสัญญาณ"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val visibleInterfaces = if (isCompactLandscape) {
                systemSnapshot.interfaces.take(2)
            } else {
                systemSnapshot.interfaces
            }
            Column(verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 6.dp else 8.dp)) {
                visibleInterfaces.forEach { iface ->
                    val isHotspotOrWifi = iface.kind == InterfaceKind.HOTSPOT_AP || iface.kind == InterfaceKind.WIFI
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = if (isCompactLandscape) 10.dp else 14.dp,
                                    end = 6.dp,
                                    top = if (isCompactLandscape) 4.dp else 8.dp,
                                    bottom = if (isCompactLandscape) 4.dp else 8.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = iface.name,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    StatusPill(
                                        label = iface.kind.labelTh,
                                        icon = Icons.Rounded.Lan,
                                        containerColor = if (isHotspotOrWifi) {
                                            semantic.emeraldContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (isHotspotOrWifi) {
                                            semantic.onEmeraldContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = iface.ipv4,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = MonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    copyTextToClipboard(context, "IP ${iface.name}", iface.ipv4)
                                    onCopied("IP ${iface.ipv4}")
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_interface_ip_${iface.name}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "คัดลอก IP ${iface.ipv4}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
