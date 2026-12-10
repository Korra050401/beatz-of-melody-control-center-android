package de.beatzofmelody.controlcenter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.beatzofmelody.controlcenter.ui.components.CcCosmicBackground
import de.beatzofmelody.controlcenter.ui.components.CcLoadingBox
import de.beatzofmelody.controlcenter.ui.screens.*
import de.beatzofmelody.controlcenter.BuildConfig
import de.beatzofmelody.controlcenter.ui.theme.BomColors
import de.beatzofmelody.controlcenter.update.AppUpdater
import de.beatzofmelody.controlcenter.update.UpdateDialog
import de.beatzofmelody.controlcenter.viewmodel.CcDestination
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterUiState
import de.beatzofmelody.controlcenter.viewmodel.ControlCenterViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlCenterApp(vm: ControlCenterViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        AppUpdater.checkForUpdates(silent = true)
    }
    UpdateDialog()

    if (state.authChecking) {
        Box(modifier = Modifier.fillMaxSize()) {
            CcCosmicBackground()
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CcLoadingBox("Verbinde mit Beatz of Melody Control Center …")
            }
        }
        return
    }

    if (!state.authenticated) {
        LoginScreen(
            state = state,
            onLogin = { id, pw, rem -> vm.login(id, pw, rem) }
        )
        return
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current

    val openWebmail: () -> Unit = {
        val url = state.webmailUrl.ifBlank { "https://mail.beatz-of-melody.de/" }
        runCatching { uriHandler.openUri(url) }
            .onFailure { vm.notifyMessage("Team-Webmail konnte nicht geöffnet werden.", isError = true) }
    }

    LaunchedEffect(state.feedback?.id) {
        val fb = state.feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = fb.message,
            duration = SnackbarDuration.Short
        )
        vm.clearFeedback()
    }

    val visibleDestinations = state.visibleDestinations()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ControlCenterDrawerContent(
                state = state,
                destinations = visibleDestinations,
                onSelect = { dest ->
                    vm.navigateTo(dest)
                    scope.launch { drawerState.close() }
                },
                onOpenWebmail = {
                    scope.launch { drawerState.close() }
                    openWebmail()
                },
                onCheckUpdate = {
                    scope.launch {
                        drawerState.close()
                        AppUpdater.checkForUpdates(silent = false)
                    }
                },
                onLogout = {
                    scope.launch { drawerState.close() }
                    vm.logout()
                }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            CcCosmicBackground()

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        val isError = state.feedback?.isError == true
                        Snackbar(
                            snackbarData = data,
                            containerColor = if (isError) Color(0xFF3E1827) else Color(0xFF142B27),
                            contentColor = BomColors.TextPrimary,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = BomColors.SurfacePanel.copy(alpha = 0.92f),
                            titleContentColor = BomColors.TextPrimary
                        ),
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "Menü öffnen", tint = BomColors.TextPrimary)
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = "Beatz of Melody / ${state.currentDestination.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BomColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = state.currentDestination.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = BomColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(BomColors.LiveMint)
                                )
                                IconButton(onClick = { vm.refreshCurrent() }) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Aktualisieren", tint = BomColors.NeonCyan)
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    val quickBarItems = remember(visibleDestinations) {
                        val preferred = listOf(
                            CcDestination.DASHBOARD,
                            CcDestination.STUDIO,
                            CcDestination.SCHEDULE,
                            CcDestination.APPLICATIONS
                        )
                        preferred.filter { it in visibleDestinations }.take(4)
                    }
                    NavigationBar(
                        containerColor = BomColors.SurfacePanel.copy(alpha = 0.96f),
                        contentColor = BomColors.TextPrimary
                    ) {
                        quickBarItems.forEach { dest ->
                            val selected = state.currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.navigateTo(dest) },
                                icon = {
                                    Icon(destinationIcon(dest), contentDescription = dest.title)
                                },
                                label = {
                                    Text(
                                        text = dest.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BomColors.NeonCyan,
                                    selectedTextColor = BomColors.NeonCyan,
                                    unselectedIconColor = BomColors.TextSecondary,
                                    unselectedTextColor = BomColors.TextSecondary,
                                    indicatorColor = BomColors.DeepViolet.copy(alpha = 0.3f)
                                )
                            )
                        }
                        NavigationBarItem(
                            selected = state.currentDestination !in quickBarItems,
                            onClick = { scope.launch { drawerState.open() } },
                            icon = { Icon(Icons.Default.Apps, contentDescription = "Alle Bereiche") },
                            label = { Text("Mehr", style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = BomColors.ElectricViolet,
                                selectedTextColor = BomColors.ElectricViolet,
                                unselectedIconColor = BomColors.TextSecondary,
                                unselectedTextColor = BomColors.TextSecondary,
                                indicatorColor = BomColors.DeepViolet.copy(alpha = 0.3f)
                            )
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (state.currentDestination) {
                        CcDestination.DASHBOARD -> DashboardScreen(
                            state = state,
                            onNavigate = { vm.navigateTo(it) },
                            onRefreshListeners = { vm.loadListenerCount() },
                            onRefreshPlaylistStats = { vm.loadPlaylistStats() },
                            onKickModerator = { reason, banDj, onSuccess ->
                                vm.kickStreamModerator(reason, banDj, onSuccess)
                            },
                            onOpenWebmail = openWebmail
                        )
                        CcDestination.SCHEDULE -> ScheduleScreen(
                            state = state,
                            onSaveShow = { id, title, mod, dates, start, end, desc, sort, musicReq, active, ok ->
                                vm.saveShow(id, title, mod, dates, start, end, desc, sort, musicReq, active, ok)
                            },
                            onToggleShow = { vm.toggleShow(it) },
                            onToggleMusicRequests = { id, en -> vm.toggleShowMusicRequests(id, en) },
                            onDeleteShow = { vm.deleteShow(it) }
                        )
                        CcDestination.STUDIO -> StudioScreen(
                            state = state,
                            onToggleOwnMusicRequests = { showId, en -> vm.toggleStudioMusicRequests(showId, en) },
                            onAcceptMusicRequest = { vm.acceptMusicRequest(it) },
                            onDeleteMusicRequest = { vm.deleteMusicRequest(it) },
                            onModerateChat = { chatId, action -> vm.moderateListenerChat(chatId, action) },
                            onKickModerator = { reason, banDj, onSuccess ->
                                vm.kickStreamModerator(reason, banDj, onSuccess)
                            }
                        )
                        CcDestination.TEAM -> TeamScreen(
                            state = state,
                            resolveImageUrl = { vm.api.resolveAbsoluteUrl(it) },
                            onSaveMember = { id, type, name, roles, bio, sort, active, guardian, user, email, pw, loginRole, removeImg, bytes, mime, fname, ok ->
                                vm.saveTeamMember(
                                    id, type, name, roles, bio, sort, active, guardian,
                                    user, email, pw, loginRole, removeImg, bytes, mime, fname, ok
                                )
                            },
                            onToggleMember = { vm.toggleTeamMember(it) },
                            onDeleteMember = { vm.deleteTeamMember(it) }
                        )
                        CcDestination.APPLICATIONS -> ApplicationsScreen(
                            state = state,
                            onFilter = { st, q -> vm.loadApplications(st, q) },
                            onUpdateStatus = { id, st -> vm.updateApplicationStatus(id, st) },
                            onAssign = { id, adm -> vm.assignApplication(id, adm) },
                            onAddNote = { id, note, ok -> vm.addApplicationNote(id, note, ok) },
                            onEditNote = { id, noteId, note, ok -> vm.editApplicationNote(id, noteId, note, ok) },
                            onDeleteNote = { id, noteId -> vm.deleteApplicationNote(id, noteId) },
                            onDeleteApplication = { vm.deleteApplication(it) }
                        )
                        CcDestination.PASSWORD -> PasswordScreen(
                            state = state,
                            onChangePassword = { cur, newPw, conf, ok -> vm.changePassword(cur, newPw, conf, ok) }
                        )
                        CcDestination.USERS -> UsersScreen(
                            state = state,
                            onCreateUser = { u, d, e, p, s, r, ok -> vm.createUser(u, d, e, p, s, r, ok) },
                            onUpdateUser = { id, u, d, e, p, s, r, ok -> vm.updateUser(id, u, d, e, p, s, r, ok) },
                            onDeleteUser = { vm.deleteUser(it) }
                        )
                        CcDestination.PERMISSIONS -> PermissionsScreen(
                            state = state,
                            onSaveRolePermissions = { roleId, perms -> vm.saveRolePermissions(roleId, perms) }
                        )
                        CcDestination.SETTINGS -> SettingsScreen(
                            state = state,
                            onSaveMaintenance = { en, msg -> vm.saveMaintenance(en, msg) }
                        )
                        CcDestination.DATABASE -> DatabaseScreen(
                            state = state,
                            onSelectTable = { t, p -> vm.loadDatabase(t, p) },
                            onCreateBackup = { vm.createBackup(it) },
                            onDeleteBackup = { vm.deleteBackup(it) },
                            onDownloadBackup = { file, cb -> vm.downloadBackupBytes(file, cb) },
                            onRestoreFromSaved = { file, ok -> vm.restoreBackupFromSaved(file, ok) },
                            onRestoreFromUpload = { bytes, name, ok -> vm.restoreBackupFromUpload(bytes, name, ok) },
                            onNotify = { msg, err -> vm.notifyMessage(msg, err) }
                        )
                        CcDestination.AUDIT_LOG -> AuditLogScreen(
                            state = state,
                            onSearch = { vm.loadAuditLog(it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlCenterDrawerContent(
    state: ControlCenterUiState,
    destinations: List<CcDestination>,
    onSelect: (CcDestination) -> Unit,
    onOpenWebmail: () -> Unit,
    onCheckUpdate: () -> Unit,
    onLogout: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = Color(0xFF0E111B),
        drawerContentColor = BomColors.TextPrimary,
        modifier = Modifier.widthIn(max = 310.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            // Brand Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BomColors.PrimaryGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "B",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = BomColors.TextPrimary
                    )
                }
                Column {
                    Text("Beatz of Melody", style = MaterialTheme.typography.titleMedium, color = BomColors.TextPrimary)
                    Text(
                        "CONTROL CENTER",
                        style = MaterialTheme.typography.labelSmall,
                        color = BomColors.NeonCyan,
                        letterSpacing = 1.4.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = BomColors.Border)

            // Scrollable Navigation Sections (WORKSPACE & SYSTEM)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val workspaceItems = destinations.filter { it.section == "WORKSPACE" }
                val systemItems = destinations.filter { it.section == "SYSTEM" }

                Text(
                    "WORKSPACE",
                    style = MaterialTheme.typography.labelSmall,
                    color = BomColors.TextMuted,
                    letterSpacing = 1.3.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
                workspaceItems.forEach { dest ->
                    DrawerNavItem(
                        destination = dest,
                        selected = state.currentDestination == dest,
                        onClick = { onSelect(dest) }
                    )
                }
                if (state.hasPermission("mail.webmail.access")) {
                    DrawerNavItem(
                        label = "Team-Webmail",
                        icon = Icons.Default.Email,
                        selected = false,
                        trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                        onClick = onOpenWebmail
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "SYSTEM",
                    style = MaterialTheme.typography.labelSmall,
                    color = BomColors.TextMuted,
                    letterSpacing = 1.3.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
                systemItems.forEach { dest ->
                    DrawerNavItem(
                        destination = dest,
                        selected = state.currentDestination == dest,
                        onClick = { onSelect(dest) }
                    )
                }

                if (state.isSuperAdmin) {
                    DrawerNavItem(
                        label = "Wartungsmodus",
                        icon = Icons.Default.Build,
                        selected = false,
                        onClick = { onSelect(CcDestination.SETTINGS) }
                    )
                }
                if (BuildConfig.ENABLE_SELF_UPDATER) {
                    DrawerNavItem(
                        label = "Nach App-Update suchen",
                        icon = Icons.Default.SystemUpdate,
                        selected = false,
                        onClick = onCheckUpdate
                    )
                }
            }

            HorizontalDivider(color = BomColors.Border)
            Spacer(modifier = Modifier.height(10.dp))

            // User Profile Chip + Logout (exact match to sidebar-bottom)
            val displayName = state.user?.displayName?.ifBlank { "Teamkonto" } ?: "Teamkonto"
            val roleLabel = state.user?.roleLabel ?: "Teamkonto"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(BomColors.SurfacePanelLight)
                    .border(1.dp, BomColors.Border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(BomColors.DeepViolet),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "B",
                        style = MaterialTheme.typography.titleMedium,
                        color = BomColors.TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(displayName, style = MaterialTheme.typography.titleSmall, color = BomColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(roleLabel, style = MaterialTheme.typography.bodySmall, color = BomColors.TextMuted)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, BomColors.CoralError.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = BomColors.CoralError.copy(alpha = 0.12f),
                    contentColor = Color(0xFFFFB4C6)
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Abmelden")
            }
        }
    }
}

@Composable
private fun DrawerNavItem(
    destination: CcDestination,
    selected: Boolean,
    onClick: () -> Unit
) = DrawerNavItem(
    label = destination.title,
    icon = destinationIcon(destination),
    selected = selected,
    onClick = onClick
)

@Composable
private fun DrawerNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) BomColors.DeepViolet.copy(alpha = 0.30f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) BomColors.ElectricViolet.copy(alpha = 0.5f) else Color.Transparent,
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) BomColors.NeonCyan else BomColors.TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) BomColors.TextPrimary else BomColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = BomColors.TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private fun destinationIcon(destination: CcDestination): ImageVector = when (destination) {
    CcDestination.DASHBOARD -> Icons.Default.Home
    CcDestination.SCHEDULE -> Icons.Default.CalendarMonth
    CcDestination.STUDIO -> Icons.Default.Radio
    CcDestination.TEAM -> Icons.Default.Stars
    CcDestination.APPLICATIONS -> Icons.AutoMirrored.Filled.Assignment
    CcDestination.PASSWORD -> Icons.Default.Lock
    CcDestination.USERS -> Icons.Default.Group
    CcDestination.PERMISSIONS -> Icons.Default.Key
    CcDestination.SETTINGS -> Icons.Default.Settings
    CcDestination.DATABASE -> Icons.Default.Storage
    CcDestination.AUDIT_LOG -> Icons.AutoMirrored.Filled.ListAlt
}
