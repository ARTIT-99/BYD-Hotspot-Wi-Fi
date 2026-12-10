package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.WifiProfileEntity
import com.example.ui.components.AttoCard
import com.example.ui.components.InWindowModalOverlay
import com.example.ui.components.StatusPill
import com.example.ui.components.copyTextToClipboard
import com.example.ui.theme.Atto3Theme
import com.example.ui.theme.MonoFontFamily

@Composable
fun LibraryScreen(
    isWideLayout: Boolean = false,
    isCompactLandscape: Boolean = false,
    wifiProfiles: List<WifiProfileEntity>,
    onShowProfileQr: (WifiProfileEntity) -> Unit,
    onSaveWifiProfile: (WifiProfileEntity?, String, String, String, String, Boolean) -> Unit,
    onDeleteWifiProfile: (WifiProfileEntity) -> Unit,
    onCopied: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var editingProfile by remember { mutableStateOf<WifiProfileEntity?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val outerHorizontalPadding = if (isCompactLandscape) 14.dp else 20.dp
    val outerVerticalPadding = if (isCompactLandscape) 10.dp else 16.dp
    val sectionSpacing = if (isCompactLandscape) 10.dp else 14.dp

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = outerHorizontalPadding, vertical = outerVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "โปรไฟล์ Hotspot Wi-Fi",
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
                        text = "บันทึกชื่อ Wi-Fi และรหัสผ่านของรถ BYD ATTO 3 เพื่อเปิด QR Code แชร์ได้ตลอดเวลา",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    editingProfile = null
                    showProfileDialog = true
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("library_add_button"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("เพิ่มโปรไฟล์")
            }
        }

        if (wifiProfiles.isEmpty()) {
            AttoCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = if (isCompactLandscape) 14.dp else 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (isCompactLandscape) 10.dp else 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "ยังไม่มีโปรไฟล์ Hotspot ที่บันทึกไว้",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "กด \"เพิ่มโปรไฟล์\" เพื่อบันทึกชื่อ Wi-Fi และรหัสผ่านของรถไว้เปิด QR Code ได้ตลอดเวลา",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (isWideLayout || isCompactLandscape) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (isCompactLandscape) 10.dp else 14.dp),
                contentPadding = PaddingValues(bottom = if (isCompactLandscape) 8.dp else 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(wifiProfiles, key = { it.id }) { profile ->
                    WifiProfileItemCard(
                        profile = profile,
                        isCompactLandscape = isCompactLandscape,
                        onShowQr = { onShowProfileQr(profile) },
                        onCopyPassword = {
                            copyTextToClipboard(context, "Password", profile.password)
                            onCopied("รหัสผ่าน ${profile.ssid}")
                        },
                        onEdit = {
                            editingProfile = profile
                            showProfileDialog = true
                        },
                        onDelete = { onDeleteWifiProfile(profile) }
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(wifiProfiles, key = { it.id }) { profile ->
                    WifiProfileItemCard(
                        profile = profile,
                        isCompactLandscape = false,
                        onShowQr = { onShowProfileQr(profile) },
                        onCopyPassword = {
                            copyTextToClipboard(context, "Password", profile.password)
                            onCopied("รหัสผ่าน ${profile.ssid}")
                        },
                        onEdit = {
                            editingProfile = profile
                            showProfileDialog = true
                        },
                        onDelete = { onDeleteWifiProfile(profile) }
                    )
                }
            }
        }
    }

    if (showProfileDialog) {
        WifiProfileEditDialog(
            existing = editingProfile,
            onDismiss = { showProfileDialog = false },
            onSave = { label, ssid, password, security, isDefault ->
                onSaveWifiProfile(editingProfile, label, ssid, password, security, isDefault)
                showProfileDialog = false
            }
        )
    }
}

@Composable
private fun WifiProfileItemCard(
    profile: WifiProfileEntity,
    isCompactLandscape: Boolean,
    onShowQr: () -> Unit,
    onCopyPassword: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    AttoCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = if (isCompactLandscape) 12.dp else 20.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            label = if (isCompactLandscape) "หลัก" else "โปรไฟล์หลัก",
                            icon = Icons.Rounded.Wifi,
                            containerColor = semantic.ceruleanContainer,
                            contentColor = semantic.onCeruleanContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (isCompactLandscape) 4.dp else 6.dp))
                Text(
                    text = "SSID: ${profile.ssid}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (profile.password.isBlank()) "ไม่มีรหัสผ่าน (${profile.securityType})"
                    else "รหัสผ่าน: ${profile.password} (${profile.securityType})",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_profile_${profile.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "แก้ไขโปรไฟล์ ${profile.label}"
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_profile_${profile.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "ลบโปรไฟล์ ${profile.label}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isCompactLandscape) 8.dp else 12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onShowQr,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("profile_show_qr_${profile.id}"),
                shape = MaterialTheme.shapes.medium,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isCompactLandscape) "แสดง QR" else "แสดง QR แชร์ Wi-Fi",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (profile.password.isNotBlank()) {
                OutlinedButton(
                    onClick = onCopyPassword,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("profile_copy_pw_${profile.id}"),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("คัดลอกรหัส", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun WifiProfileEditDialog(
    existing: WifiProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (label: String, ssid: String, password: String, security: String, isDefault: Boolean) -> Unit
) {
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var ssid by remember { mutableStateOf(existing?.ssid ?: "") }
    var password by remember { mutableStateOf(existing?.password ?: "") }
    var security by remember { mutableStateOf(existing?.securityType ?: "WPA") }
    var isDefault by remember { mutableStateOf(existing?.isDefault ?: false) }

    val isValid = label.isNotBlank() && ssid.isNotBlank()

    InWindowModalOverlay(onDismiss = onDismiss) {
        Text(
            text = if (existing == null) "เพิ่มโปรไฟล์ Hotspot" else "แก้ไขโปรไฟล์ Hotspot",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("ชื่อเรียกโปรไฟล์") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_label_input")
            )
            OutlinedTextField(
                value = ssid,
                onValueChange = { ssid = it },
                label = { Text("ชื่อ Wi-Fi (SSID)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_ssid_input")
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("รหัสผ่าน (เว้นว่างถ้าไม่มี)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_password_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = security == "WPA",
                    onClick = { security = "WPA" },
                    label = { Text("WPA/WPA2") }
                )
                FilterChip(
                    selected = security == "NOPASS",
                    onClick = { security = "NOPASS" },
                    label = { Text("Open (ไม่มีรหัส)") }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = isDefault,
                    onCheckedChange = { isDefault = it }
                )
                Text("ตั้งเป็นโปรไฟล์ Hotspot หลักบนแดชบอร์ด")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("ยกเลิก")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onSave(label, ssid, password, security, isDefault) },
                enabled = isValid,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_profile_confirm_button")
            ) {
                Text("บันทึก")
            }
        }
    }
}
