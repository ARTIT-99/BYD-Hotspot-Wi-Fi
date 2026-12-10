package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.Atto3ViewModel
import com.example.ui.components.InWindowModalOverlay
import com.example.ui.components.QrPreviewDialog
import com.example.ui.components.copyTextToClipboard
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsHotspotScreen
import com.example.ui.theme.Atto3LinkTheme
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object LibraryRoute

@Serializable
data object SettingsHotspotRoute

private data class NavDestinationItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Atto3LinkTheme {
                Atto3LinkApp()
            }
        }
    }
}

@Composable
fun Atto3LinkApp(
    viewModel: Atto3ViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val hotspotState by viewModel.hotspotState.collectAsStateWithLifecycle()
    val hotspotQrBitmap by viewModel.activeHotspotQrBitmap.collectAsStateWithLifecycle()
    val hasHotspotPermission by viewModel.hasHotspotPermission.collectAsStateWithLifecycle()
    val selectedBand by viewModel.selectedBand.collectAsStateWithLifecycle()
    val connectedClientCount by viewModel.connectedClientCount.collectAsStateWithLifecycle()
    val connectedClientIps by viewModel.connectedClientIps.collectAsStateWithLifecycle()
    val isClientQuotaReached by viewModel.isClientQuotaReached.collectAsStateWithLifecycle()
    val autoOffRemainingSeconds by viewModel.autoOffRemainingSeconds.collectAsStateWithLifecycle()
    val systemSnapshot by viewModel.systemSnapshot.collectAsStateWithLifecycle()
    val qrPreviewModal by viewModel.qrPreviewModal.collectAsStateWithLifecycle()
    val wifiProfiles by viewModel.wifiProfiles.collectAsStateWithLifecycle()
    val showFirstLaunchAdbPopup by viewModel.showFirstLaunchAdbPopup.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionsResult()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemStatus()
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val destinations = remember {
        listOf(
            NavDestinationItem(
                route = DashboardRoute,
                label = "หน้าหลัก",
                selectedIcon = Icons.Rounded.WifiTethering,
                unselectedIcon = Icons.Outlined.WifiTethering,
                testTag = "nav_dashboard"
            ),
            NavDestinationItem(
                route = LibraryRoute,
                label = "โปรไฟล์ Wi-Fi",
                selectedIcon = Icons.Rounded.QrCode2,
                unselectedIcon = Icons.Outlined.QrCode2,
                testTag = "nav_library"
            )
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isInSettings = currentDestination?.hasRoute(SettingsHotspotRoute::class) == true

    val navigateTo: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isLandscape = maxWidth > maxHeight
        val useRightNavigationRail = isLandscape
        val isWideContent = isLandscape || maxWidth >= 700.dp
        val isCompactHeight = maxHeight < 480.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRightNavigationRail && !isInSettings) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        destinations.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute,
                        enterTransition = { fadeIn(animationSpec = tween(140)) },
                        exitTransition = { fadeOut(animationSpec = tween(120)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(140)) },
                        popExitTransition = { fadeOut(animationSpec = tween(120)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1280.dp)
                    ) {
                        composable<DashboardRoute> {
                            DashboardScreen(
                                isWideLayout = isWideContent,
                                isCompactLandscape = isLandscape,
                                hotspotState = hotspotState,
                                hasHotspotPermission = hasHotspotPermission,
                                selectedBand = selectedBand,
                                connectedClientCount = connectedClientCount,
                                connectedClientIps = connectedClientIps,
                                isClientQuotaReached = isClientQuotaReached,
                                autoOffRemainingSeconds = autoOffRemainingSeconds,
                                systemSnapshot = systemSnapshot,
                                wifiProfiles = wifiProfiles,
                                onRequestHotspotPermission = {
                                    permissionLauncher.launch(viewModel.requiredRuntimePermissions())
                                },
                                onToggleLocalHotspot = { viewModel.toggleLocalHotspot() },
                                onOpenSettings = {
                                    navController.navigate(SettingsHotspotRoute) {
                                        launchSingleTop = true
                                    }
                                },
                                onShowProfileQr = { viewModel.showWifiProfileQr(it) },
                                onRefreshStatus = {
                                    viewModel.refreshSystemStatus(force = true)
                                }
                            )
                        }

                        composable<SettingsHotspotRoute> {
                            SettingsHotspotScreen(
                                isWideLayout = isWideContent,
                                isCompactLandscape = isLandscape,
                                hotspotState = hotspotState,
                                hotspotQrBitmap = hotspotQrBitmap,
                                selectedBand = selectedBand,
                                systemSnapshot = systemSnapshot,
                                defaultWifiProfile = wifiProfiles.firstOrNull { it.isDefault } ?: wifiProfiles.firstOrNull(),
                                onBack = { navController.navigateUp() },
                                onSelectBand = { viewModel.selectBand(it) },
                                onShowProfileQr = { viewModel.showWifiProfileQr(it) },
                                onOpenSystemHotspotSettings = { viewModel.openSystemHotspotSettings() },
                                onCopied = { viewModel.notifyCopied(it) }
                            )
                        }

                        composable<LibraryRoute> {
                            LibraryScreen(
                                isWideLayout = isWideContent,
                                isCompactLandscape = isLandscape,
                                wifiProfiles = wifiProfiles,
                                onShowProfileQr = { viewModel.showWifiProfileQr(it) },
                                onSaveWifiProfile = { existing, label, ssid, pw, sec, isDef ->
                                    viewModel.saveWifiProfile(existing, label, ssid, pw, sec, isDef)
                                },
                                onDeleteWifiProfile = { viewModel.deleteWifiProfile(it) },
                                onCopied = { viewModel.notifyCopied(it) }
                            )
                        }
                    }
                }

                // Right-side Taskbar when in landscape mode
                if (useRightNavigationRail && !isInSettings) {
                    VerticalDivider(color = MaterialTheme.colorScheme.outline)
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(80.dp)
                            .testTag("right_landscape_taskbar"),
                        header = if (!isCompactHeight) {
                            {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_brand_badge),
                                        contentDescription = "ไอคอนแอป BYD Hotspot Wifi",
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "BYD",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        } else {
                            null
                        }
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                        ) {
                            destinations.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        }
        if (showFirstLaunchAdbPopup) {
            FirstLaunchAllowAdbDialog(
                isAdbAlreadyEnabled = systemSnapshot.isAdbEnabled,
                onAllow = { viewModel.onAllowAdbFromFirstLaunchPopup() },
                onDismiss = { viewModel.onDismissFirstLaunchAdbPopup() }
            )
        }

        qrPreviewModal?.let { modalState ->
            QrPreviewDialog(
                state = modalState,
                onCopyPayload = {
                    copyTextToClipboard(context, modalState.title, modalState.payload)
                    viewModel.notifyCopied("ข้อมูล QR Code")
                },
                onDismiss = { viewModel.dismissQrModal() }
            )
        }
    }
}

@Composable
private fun FirstLaunchAllowAdbDialog(
    isAdbAlreadyEnabled: Boolean,
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    InWindowModalOverlay(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Usb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "อนุญาต ADB Debugging",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isAdbAlreadyEnabled) {
                    "ตรวจพบว่าเปิดใช้งาน ADB Debugging บนรถ BYD ATTO 3 (DiLink 3.0) แล้ว กด \"อนุญาต\" เพื่อยืนยันสิทธิ์หรือตรวจเช็กการตั้งค่า"
                } else {
                    "เปิดใช้งานและอนุญาตสิทธิ์ ADB Debugging สำหรับรถ BYD ATTO 3 (DiLink 3.0) ในการใช้งานครั้งแรก"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("first_launch_skip_adb_button")
                ) {
                    Text("ข้ามไปก่อน")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onAllow,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("first_launch_allow_adb_button")
                ) {
                    Text("อนุญาต (Allow ADB)")
                }
            }
        }
    }
}
