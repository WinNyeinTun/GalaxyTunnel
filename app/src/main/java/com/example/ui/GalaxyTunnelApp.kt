package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.i18n.GalaxyCopy
import com.example.i18n.GalaxyStrings
import com.example.model.AppDestination
import com.example.model.AppLanguage
import com.example.model.ConnectionMode
import com.example.model.VpnConnectionState
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.GalaxyRocketBadge
import com.example.ui.components.LiquidBrandText
import com.example.ui.components.LocalDecorativeAnimationsEnabled
import com.example.util.HapticStyle
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.ConnectionLogsScreen
import com.example.ui.screens.HelpLinksScreen
import com.example.ui.screens.ImportConfigScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.screens.SettingsScreenFull
import com.example.ui.screens.SplashScreenOverlay
import com.example.ui.theme.FiraCodeFontFamily
import com.example.ui.theme.GalaxyBlue
import com.example.ui.theme.GalaxyTheme
import com.example.viewmodel.GalaxyUiState
import com.example.viewmodel.GalaxyViewModel
import kotlinx.coroutines.launch

@Composable
fun GalaxyTunnelApp(
    viewModel: GalaxyViewModel,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val copy = remember(state.language) { GalaxyStrings.of(state.language) }
    val colors = GalaxyTheme.colors
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.startTunnelNow()
        } else {
            viewModel.onVpnPermissionDenied()
        }
    }

    fun launchTunnelWithVpnCheck() {
        if (state.coreSettings.connectionMode == ConnectionMode.PROXY) {
            viewModel.startTunnelNow()
            return
        }
        val prepareIntent = VpnService.prepare(context)
        if (prepareIntent != null) {
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            viewModel.startTunnelNow()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        // Proceed to start VPN even if notifications were denied
        launchTunnelWithVpnCheck()
    }

    fun handlePowerButtonTap() {
        if (state.vpnState != VpnConnectionState.DISCONNECTED) {
            viewModel.triggerHaptic(HapticStyle.HEAVY_ACTION)
            viewModel.stopTunnelNow()
            return
        }
        if (!state.isOnline) {
            viewModel.triggerOfflineBlockedFeedback()
            return
        }
        viewModel.triggerHaptic(HapticStyle.HEAVY_ACTION)
        if (state.activeServer == null) {
            viewModel.notifyNoServerSelected()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        launchTunnelWithVpnCheck()
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    // Back button closes drawer first, then returns secondary pages to Servers home
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = !drawerState.isOpen && state.currentDestination != AppDestination.SERVERS) {
        viewModel.navigateTo(AppDestination.SERVERS)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalDecorativeAnimationsEnabled provides !state.startup.isVisible) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                GalaxySidebarDrawer(
                    state = state,
                    copy = copy,
                    onSelectDestination = { destination ->
                        scope.launch { drawerState.close() }
                        viewModel.navigateTo(destination)
                    },
                    onClose = { scope.launch { drawerState.close() } },
                )
            },
        ) {
            Scaffold(
                containerColor = colors.bgPrimary,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    GalaxyTopHeaderBar(
                        language = state.language,
                        copy = copy,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onSelectLanguage = viewModel::setLanguage,
                    )
                },
                bottomBar = {
                    GalaxyBottomNavBar(
                        current = state.currentDestination,
                        copy = copy,
                        onSelect = viewModel::navigateTo,
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val tabOrder = remember {
                        mapOf(
                            AppDestination.SERVERS to 0,
                            AppDestination.IMPORT to 1,
                            AppDestination.SETTINGS to 2,
                            AppDestination.HELP to 3,
                        )
                    }
                    val ease = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
                    AnimatedContent(
                        targetState = state.currentDestination,
                        transitionSpec = {
                            val fromIdx = tabOrder[initialState]
                            val toIdx = tabOrder[targetState]
                            if (fromIdx != null && toIdx != null && fromIdx != toIdx) {
                                val dir = if (toIdx > fromIdx) 1 else -1
                                (fadeIn(tween(340, easing = ease)) +
                                    slideInHorizontally(tween(380, easing = ease)) { w -> dir * (w / 5) })
                                    .togetherWith(
                                        fadeOut(tween(180)) +
                                            slideOutHorizontally(tween(240, easing = ease)) { w -> -dir * (w / 10) }
                                    )
                            } else {
                                (fadeIn(tween(280, easing = ease)) +
                                    slideInVertically(tween(340, easing = ease)) { it / 20 })
                                    .togetherWith(fadeOut(tween(160)))
                            }
                        },
                        label = "page_transition",
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                    ) { destination ->
                        when (destination) {
                            AppDestination.SERVERS -> ServersScreen(
                                state = state,
                                copy = copy,
                                onPowerClick = ::handlePowerButtonTap,
                                onDismissVpnError = viewModel::dismissVpnError,
                                onManualUpdate = viewModel::refreshServersManually,
                                onRetryInternet = viewModel::checkConnectivityAndRetry,
                                onRefreshExitIp = { viewModel.checkRealExitIp(initialDelayMs = 0L) },
                                onPingAll = viewModel::manualPingAllActiveGroup,
                                onSelectFastest = viewModel::selectFastestServer,
                                onToggleSortByPing = viewModel::toggleSortByPing,
                                onToggleServerList = viewModel::toggleServerListExpanded,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectServer = viewModel::selectServer,
                                onPingServer = viewModel::pingServer,
                                onSwitchGroup = viewModel::switchServerGroup,
                                onCreateGroup = viewModel::createServerGroup,
                                onDeleteGroup = viewModel::deleteServerGroup,
                                onNavigateToImportForGroup = viewModel::navigateToImportForGroup,
                            )
                            AppDestination.IMPORT -> ImportConfigScreen(
                                state = state,
                                copy = copy,
                                onImportClipboard = viewModel::importFromClipboard,
                                onImportFileUri = viewModel::importFromLocalFileUri,
                                onDecodeQrImageUri = viewModel::decodeQrImageUri,
                                onQrScanned = viewModel::onQrCodeScanned,
                                onInputTextChange = viewModel::updateImportInputText,
                                onSelectProtocol = viewModel::selectBuilderProtocol,
                                onSelectTransport = viewModel::selectBuilderTransport,
                                onUpdateDraft = viewModel::updateBuilderDraft,
                                onLoadUriIntoBuilder = viewModel::loadUriIntoBuilder,
                                onBuildUri = viewModel::buildUriFromBuilder,
                                onSelectTargetGroup = viewModel::setImportTargetGroup,
                                onCreateGroup = viewModel::createServerGroup,
                                onDeleteGroup = viewModel::deleteServerGroup,
                                onSaveConfigs = viewModel::saveImportedConfigs,
                                onCopyImported = viewModel::copyImportedConfig,
                                onEditImported = viewModel::editImportedConfig,
                                onDeleteImported = viewModel::deleteImportedConfig,
                            )
                            AppDestination.SETTINGS -> SettingsScreenFull(
                                state = state,
                                copy = copy,
                                onSetConnectionMode = viewModel::setConnectionMode,
                                onSetBypassMode = viewModel::setBypassMode,
                                onApplyDnsPreset = viewModel::applyDnsPreset,
                                onSelectAutoDns = viewModel::selectAutoDns,
                                onRunDnsStabilityTest = { viewModel.runDnsStabilityTest(isManual = true) },
                                onSelectDnsFromTestResult = viewModel::selectDnsFromTestResult,
                                onMarkDnsManual = viewModel::markDnsManualMode,
                                onSaveDns = viewModel::validateAndSaveDns,
                                onClearDnsFeedback = viewModel::clearDnsFeedback,
                                onSetSplitTunnelMode = viewModel::setSplitTunnelMode,
                                onLoadInstalledApps = viewModel::loadInstalledApps,
                                onSaveSelectedApps = viewModel::saveSelectedAppPackages,
                                onSetDomainStrategy = viewModel::setDomainStrategy,
                                onSetSniffing = viewModel::setSniffingEnabled,
                                onSetMux = viewModel::setMuxEnabled,
                                onSetVibration = viewModel::setVibrationEnabled,
                                onSetTheme = viewModel::setThemeMode,
                                onSetFontSize = viewModel::setFontSize,
                            )
                            AppDestination.LOGS -> ConnectionLogsScreen(
                                state = state,
                                copy = copy,
                                onSelectFilter = viewModel::setLogFilter,
                                onCopyLogs = viewModel::copyLogsToClipboard,
                                onClearLogs = viewModel::clearLogs,
                            )
                            AppDestination.PRIVACY -> PrivacyPolicyScreen(copy = copy)
                            AppDestination.ABOUT -> AboutAppScreen(
                                copy = copy,
                                coreVersion = state.coreVersion,
                                activeTunnelMode = state.coreSettings.connectionMode.key,
                                onNavigate = viewModel::navigateTo,
                            )
                            AppDestination.HELP -> HelpLinksScreen(copy = copy)
                        }
                    }
                }
            }
        }
        }

        // Rocket Launch & Real-Time Pipeline Splash Overlay
        SplashScreenOverlay(
            pipeline = state.startup,
            language = state.language,
            copy = copy,
        )
    }
}

@Composable
private fun GalaxyTopHeaderBar(
    language: AppLanguage,
    copy: GalaxyCopy,
    onOpenDrawer: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    val colors = GalaxyTheme.colors
    Surface(
        color = colors.bgSecondary.copy(alpha = 0.96f),
        shadowElevation = if (colors.isDark) 0.dp else 1.dp,
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("open_sidebar_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = stringResource(R.string.cd_open_menu),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    GalaxyRocketBadge(containerSize = 36.dp, iconSize = 24.dp, cornerRadius = 11.dp)
                    LiquidBrandText(
                        text = copy.appTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }

                // MY / EN Language Pill Toggle
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surfaceElevated)
                        .padding(2.5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    LanguageTogglePill(
                        label = "MY",
                        selected = language == AppLanguage.MY,
                        onClick = { onSelectLanguage(AppLanguage.MY) },
                        modifier = Modifier.testTag("lang_my_button"),
                    )
                    LanguageTogglePill(
                        label = "EN",
                        selected = language == AppLanguage.EN,
                        onClick = { onSelectLanguage(AppLanguage.EN) },
                        modifier = Modifier.testTag("lang_en_button"),
                    )
                }
            }
            HorizontalDivider(color = colors.border)
        }
    }
}

@Composable
private fun LanguageTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GalaxyTheme.colors
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (selected) colors.bgSecondary else Color.Transparent,
        shadowElevation = if (selected && !colors.isDark) 1.dp else 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun GalaxySidebarDrawer(
    state: GalaxyUiState,
    copy: GalaxyCopy,
    onSelectDestination: (AppDestination) -> Unit,
    onClose: () -> Unit,
) {
    val colors = GalaxyTheme.colors
    ModalDrawerSheet(
        drawerContainerColor = colors.bgSecondary,
        drawerContentColor = colors.textPrimary,
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
            .width(288.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Drawer Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GalaxyRocketBadge(containerSize = 36.dp, iconSize = 24.dp, cornerRadius = 11.dp)
                    LiquidBrandText(
                        text = copy.appTitle,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_sidebar_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close_menu),
                        tint = colors.textSecondary,
                    )
                }
            }

            HorizontalDivider(color = colors.border)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DrawerSectionTitle(copy.sideSectionMain)
                SidebarNavItem(
                    label = copy.navServers,
                    icon = Icons.Filled.Dns,
                    iconTint = colors.accentBlue,
                    selected = state.currentDestination == AppDestination.SERVERS,
                    onClick = { onSelectDestination(AppDestination.SERVERS) },
                    testTag = "sidebar_nav_servers",
                )
                SidebarNavItem(
                    label = copy.navImport,
                    icon = Icons.Filled.FileUpload,
                    iconTint = colors.accentEmerald,
                    selected = state.currentDestination == AppDestination.IMPORT,
                    onClick = { onSelectDestination(AppDestination.IMPORT) },
                    testTag = "sidebar_nav_import",
                )
                SidebarNavItem(
                    label = copy.navSettings,
                    icon = Icons.Filled.Tune,
                    iconTint = colors.accentAmber,
                    selected = state.currentDestination == AppDestination.SETTINGS,
                    onClick = { onSelectDestination(AppDestination.SETTINGS) },
                    testTag = "sidebar_nav_settings",
                )

                HorizontalDivider(
                    color = colors.border,
                    modifier = Modifier.padding(vertical = 10.dp),
                )

                DrawerSectionTitle(copy.sideSectionInfo)
                SidebarNavItem(
                    label = copy.navLogs,
                    icon = Icons.Filled.Terminal,
                    iconTint = colors.accentViolet,
                    selected = state.currentDestination == AppDestination.LOGS,
                    badgeCount = state.logs.size,
                    onClick = { onSelectDestination(AppDestination.LOGS) },
                    testTag = "sidebar_nav_logs",
                )
                SidebarNavItem(
                    label = copy.navPrivacy,
                    icon = Icons.Filled.PrivacyTip,
                    iconTint = colors.accentTeal,
                    selected = state.currentDestination == AppDestination.PRIVACY,
                    onClick = { onSelectDestination(AppDestination.PRIVACY) },
                    testTag = "sidebar_nav_privacy",
                )
                SidebarNavItem(
                    label = copy.navAbout,
                    icon = Icons.Filled.Info,
                    iconTint = colors.accentSky,
                    selected = state.currentDestination == AppDestination.ABOUT,
                    onClick = { onSelectDestination(AppDestination.ABOUT) },
                    testTag = "sidebar_nav_about",
                )
                SidebarNavItem(
                    label = copy.navHelp,
                    icon = Icons.Filled.HelpOutline,
                    iconTint = colors.accentCyan,
                    selected = state.currentDestination == AppDestination.HELP,
                    onClick = { onSelectDestination(AppDestination.HELP) },
                    testTag = "sidebar_nav_help",
                )
            }

            HorizontalDivider(color = colors.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Galaxy Tunnel",
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                )
                Text(
                    text = "v${com.example.BuildConfig.VERSION_NAME}",
                    fontFamily = FiraCodeFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun DrawerSectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.4.sp,
        color = GalaxyTheme.colors.textSecondary,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun SidebarNavItem(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    badgeCount: Int? = null,
) {
    val colors = GalaxyTheme.colors
    val activeBg = if (colors.isDark) {
        Color(0xA6272724)
    } else {
        GalaxyBlue.copy(alpha = 0.08f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) activeBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.accentBlue),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        if (badgeCount != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = colors.accentViolet.copy(alpha = 0.14f),
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = colors.accentViolet,
                    fontFamily = FiraCodeFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun GalaxyBottomNavBar(
    current: AppDestination,
    copy: GalaxyCopy,
    onSelect: (AppDestination) -> Unit,
) {
    val colors = GalaxyTheme.colors
    val items = listOf(
        Triple(AppDestination.SERVERS, copy.navServersShort, Icons.Filled.Dns),
        Triple(AppDestination.IMPORT, copy.navImportShort, Icons.Filled.FileUpload),
        Triple(AppDestination.SETTINGS, copy.navSettings, Icons.Filled.Tune),
        Triple(AppDestination.HELP, copy.navHelpShort, Icons.Filled.HelpOutline),
    )

    Surface(
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        color = colors.bgSecondary.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = colors.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { (dest, label, icon) ->
                    val selected = current == dest
                    val tint = if (selected) colors.accentBlue else colors.textSecondary
                    val pillBg = if (selected) GalaxyBlue.copy(alpha = 0.08f) else Color.Transparent
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .testTag("bottom_nav_${dest.name.lowercase()}")
                            .clip(RoundedCornerShape(10.dp))
                            .background(pillBg)
                            .clickable { onSelect(dest) }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            color = tint,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
