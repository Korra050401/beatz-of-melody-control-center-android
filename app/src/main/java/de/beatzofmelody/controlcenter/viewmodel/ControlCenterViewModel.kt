package de.beatzofmelody.controlcenter.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.beatzofmelody.controlcenter.data.api.ControlCenterApiClient
import de.beatzofmelody.controlcenter.data.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CcDestination(val title: String, val section: String) {
    DASHBOARD("Dashboard", "WORKSPACE"),
    SCHEDULE("Sendeplan", "WORKSPACE"),
    STUDIO("Studio", "WORKSPACE"),
    TEAM("Team", "WORKSPACE"),
    APPLICATIONS("Bewerbungen", "WORKSPACE"),
    PASSWORD("Passwort ändern", "SYSTEM"),
    USERS("Benutzerverwaltung", "SYSTEM"),
    PERMISSIONS("Rechteverwaltung", "SYSTEM"),
    SETTINGS("Einstellungen", "SYSTEM"),
    DATABASE("Datenbank", "SYSTEM"),
    AUDIT_LOG("Audit-Log", "SYSTEM")
}

data class SnackbarFeedback(
    val message: String,
    val isError: Boolean = false,
    val id: Long = System.currentTimeMillis()
)

data class ControlCenterUiState(
    // Auth
    val authChecking: Boolean = true,
    val authenticated: Boolean = false,
    val user: AuthUser? = null,
    val permissions: Set<String> = emptySet(),
    val isSuperAdmin: Boolean = false,
    val webmailUrl: String = "https://mail.beatz-of-melody.de/",
    val loginBusy: Boolean = false,
    val loginError: String? = null,
    val loginNotice: String? = null,

    // Navigation & global feedback
    val currentDestination: CcDestination = CcDestination.DASHBOARD,
    val feedback: SnackbarFeedback? = null,
    val actionBusy: Boolean = false,

    // Dashboard + Listener Count + Playlist Stats + Stream Kick
    val dashboardLoading: Boolean = false,
    val dashboardError: String? = null,
    val hasControlCenterModule: Boolean = true,
    val applicationStats: ApplicationStats? = null,
    val listenerCountAvailable: Boolean? = null,
    val listenerCount: Int = 0,
    val listenerCountUpdated: String = "Wird geladen …",
    val playlistStatsAvailable: Boolean? = null,
    val playlistStatsDuration: String = "Wird geladen …",
    val playlistStatsTrackCount: Int = 0,
    val playlistStatsFolders: List<PlaylistFolderStat> = emptyList(),
    val playlistStatsMeta: String = "Wird aktualisiert …",
    val streamKickConfigured: Boolean = false,
    val streamKickBusy: Boolean = false,
    val streamKickFeedback: String? = null,
    val streamKickFeedbackIsError: Boolean = false,

    // Schedule
    val scheduleLoading: Boolean = false,
    val scheduleError: String? = null,
    val scheduleData: ScheduleResponse? = null,

    // Studio
    val studioLoading: Boolean = false,
    val studioError: String? = null,
    val studioData: StudioResponse? = null,
    val studioLastUpdated: String = "",

    // Team
    val teamLoading: Boolean = false,
    val teamError: String? = null,
    val teamData: TeamResponse? = null,

    // Applications
    val applicationsLoading: Boolean = false,
    val applicationsError: String? = null,
    val applicationsData: ApplicationsResponse? = null,
    val appFilterStatus: String = "",
    val appSearchQuery: String = "",

    // Users
    val usersLoading: Boolean = false,
    val usersError: String? = null,
    val usersData: UsersResponse? = null,

    // Permissions
    val permissionsLoading: Boolean = false,
    val permissionsError: String? = null,
    val permissionsData: PermissionsResponse? = null,

    // Settings
    val settingsLoading: Boolean = false,
    val settingsError: String? = null,
    val settingsData: SettingsResponse? = null,

    // Database
    val databaseLoading: Boolean = false,
    val databaseError: String? = null,
    val databaseData: DatabaseResponse? = null,

    // Audit Log
    val auditLoading: Boolean = false,
    val auditError: String? = null,
    val auditEntries: List<AuditLogEntry> = emptyList(),
    val auditQuery: String = ""
) {
    fun hasPermission(permission: String): Boolean {
        if (user?.accountType == "admin" || isSuperAdmin) return true
        return permissions.contains(permission)
    }

    fun visibleDestinations(): List<CcDestination> {
        val list = mutableListOf(CcDestination.DASHBOARD)
        if (hasPermission("schedule.view")) list.add(CcDestination.SCHEDULE)
        if (hasPermission("studio.access")) list.add(CcDestination.STUDIO)
        if (hasPermission("team.manage")) list.add(CcDestination.TEAM)
        if (hasPermission("applications.manage")) list.add(CcDestination.APPLICATIONS)
        list.add(CcDestination.PASSWORD)
        if (hasPermission("users.manage")) list.add(CcDestination.USERS)
        if (hasPermission("permissions.manage")) list.add(CcDestination.PERMISSIONS)
        if (hasPermission("settings.manage")) list.add(CcDestination.SETTINGS)
        if (hasPermission("database.manage")) list.add(CcDestination.DATABASE)
        if (isSuperAdmin) list.add(CcDestination.AUDIT_LOG)
        return list
    }
}

class ControlCenterViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(ControlCenterUiState())
    val uiState: StateFlow<ControlCenterUiState> = _uiState.asStateFlow()

    val api = ControlCenterApiClient(application) {
        viewModelScope.launch {
            handleSessionExpired()
        }
    }

    private var pollingJob: Job? = null
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.GERMANY)
    private val numberFmt = NumberFormat.getIntegerInstance(Locale.GERMANY)

    init {
        checkSession()
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedback = null) }
    }

    private fun showMessage(message: String, isError: Boolean = false) {
        _uiState.update {
            it.copy(feedback = SnackbarFeedback(message = message, isError = isError))
        }
    }

    private fun handleSessionExpired() {
        pollingJob?.cancel()
        _uiState.update {
            ControlCenterUiState(
                authChecking = false,
                authenticated = false,
                loginError = "Deine Sitzung ist abgelaufen. Bitte melde dich erneut an."
            )
        }
    }

    fun checkSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(authChecking = true, loginError = null) }
            try {
                val auth = api.fetchAuth()
                applyAuth(auth)
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        authChecking = false,
                        authenticated = false,
                        loginError = e.message ?: "Verbindung zum Control Center fehlgeschlagen."
                    )
                }
            }
        }
    }

    fun login(identifier: String, password: String, rememberMe: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(loginBusy = true, loginError = null, loginNotice = null) }
            try {
                val auth = api.login(identifier.trim(), password, rememberMe)
                applyAuth(auth)
            } catch (e: Throwable) {
                _uiState.update {
                    it.copy(
                        loginBusy = false,
                        loginError = e.message ?: "Anmeldung fehlgeschlagen."
                    )
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            pollingJob?.cancel()
            _uiState.update { it.copy(actionBusy = true) }
            val notice = try {
                api.logout().message ?: "Du wurdest sicher abgemeldet."
            } catch (_: Throwable) {
                "Du wurdest sicher abgemeldet."
            }
            _uiState.value = ControlCenterUiState(
                authChecking = false,
                authenticated = false,
                loginNotice = notice
            )
        }
    }

    private fun applyAuth(auth: AuthResponse) {
        if (auth.authenticated && auth.user != null) {
            _uiState.update {
                it.copy(
                    authChecking = false,
                    loginBusy = false,
                    authenticated = true,
                    user = auth.user,
                    permissions = auth.permissions.toSet(),
                    isSuperAdmin = auth.isSuperAdmin || auth.user.isSuperAdmin,
                    webmailUrl = auth.webmailUrl?.takeIf { url -> url.isNotBlank() } ?: it.webmailUrl,
                    loginError = null,
                    loginNotice = null,
                    currentDestination = CcDestination.DASHBOARD
                )
            }
            navigateTo(CcDestination.DASHBOARD)
        } else {
            _uiState.update {
                it.copy(
                    authChecking = false,
                    loginBusy = false,
                    authenticated = false,
                    user = null,
                    permissions = emptySet(),
                    isSuperAdmin = false
                )
            }
        }
    }

    fun navigateTo(destination: CcDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
        refreshDestination(destination)
        startPollingFor(destination)
    }

    fun refreshCurrent() {
        refreshDestination(_uiState.value.currentDestination)
    }

    private fun refreshDestination(destination: CcDestination) {
        when (destination) {
            CcDestination.DASHBOARD -> {
                loadDashboard()
                loadListenerCount()
                if (_uiState.value.hasPermission("stream.playlist_stats")) {
                    loadPlaylistStats()
                }
            }
            CcDestination.SCHEDULE -> loadSchedule()
            CcDestination.STUDIO -> loadStudio()
            CcDestination.TEAM -> loadTeam()
            CcDestination.APPLICATIONS -> loadApplications(_uiState.value.appFilterStatus, _uiState.value.appSearchQuery)
            CcDestination.PASSWORD -> Unit
            CcDestination.USERS -> loadUsers()
            CcDestination.PERMISSIONS -> loadPermissions()
            CcDestination.SETTINGS -> loadSettings()
            CcDestination.DATABASE -> loadDatabase(_uiState.value.databaseData?.selectedTable?.name, _uiState.value.databaseData?.selectedTable?.page ?: 1)
            CcDestination.AUDIT_LOG -> loadAuditLog(_uiState.value.auditQuery)
        }
    }

    private fun startPollingFor(destination: CcDestination) {
        pollingJob?.cancel()
        if (destination == CcDestination.DASHBOARD) {
            pollingJob = viewModelScope.launch {
                var tick = 0
                while (isActive) {
                    delay(15_000L)
                    tick++
                    val cur = _uiState.value
                    if (cur.authenticated && cur.currentDestination == CcDestination.DASHBOARD) {
                        loadListenerCount()
                        if (tick % 4 == 0 && cur.hasPermission("stream.playlist_stats")) {
                            loadPlaylistStats()
                        }
                    }
                }
            }
        } else if (destination == CcDestination.STUDIO) {
            pollingJob = viewModelScope.launch {
                while (isActive) {
                    delay(12_000L)
                    if (_uiState.value.authenticated && _uiState.value.currentDestination == CcDestination.STUDIO) {
                        loadStudio(silent = true)
                    }
                }
            }
        }
    }

    // --- Dashboard ---

    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.update { it.copy(dashboardLoading = true, dashboardError = null) }
            try {
                val resp = api.fetchDashboard()
                val shouldLoadPlaylist = _uiState.value.playlistStatsAvailable == null
                _uiState.update {
                    it.copy(
                        dashboardLoading = false,
                        user = resp.user ?: it.user,
                        permissions = if (resp.permissions.isNotEmpty()) resp.permissions.toSet() else it.permissions,
                        isSuperAdmin = resp.isSuperAdmin,
                        hasControlCenterModule = resp.hasControlCenterModule,
                        applicationStats = resp.applicationStats,
                        streamKickConfigured = resp.streamKickConfigured,
                        webmailUrl = resp.webmailUrl?.takeIf { url -> url.isNotBlank() } ?: it.webmailUrl
                    )
                }
                if (shouldLoadPlaylist && _uiState.value.hasPermission("stream.playlist_stats")) {
                    loadPlaylistStats()
                }
            } catch (e: Throwable) {
                _uiState.update { it.copy(dashboardLoading = false, dashboardError = e.message) }
            }
        }
    }

    fun loadListenerCount() {
        viewModelScope.launch {
            try {
                val res = api.fetchListenerCount()
                if (res.available) {
                    _uiState.update {
                        it.copy(
                            listenerCountAvailable = true,
                            listenerCount = res.listeners,
                            listenerCountUpdated = "Zuletzt aktualisiert: ${timeFmt.format(Date())}"
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            listenerCountAvailable = false,
                            listenerCountUpdated = res.message.ifBlank { "Hörerzahl gerade nicht verfügbar" }
                        )
                    }
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        listenerCountAvailable = false,
                        listenerCountUpdated = "Hörerzahl gerade nicht verfügbar"
                    )
                }
            }
        }
    }

    fun loadPlaylistStats() {
        viewModelScope.launch {
            try {
                val res = api.fetchPlaylistStats()
                if (res.available && res.formatted.isNotBlank()) {
                    val trackLabel = "${numberFmt.format(res.trackCount)} Titel"
                    val meta = if (res.folders.isNotEmpty()) {
                        "$trackLabel · ${numberFmt.format(res.folders.size)} Ordner"
                    } else {
                        trackLabel
                    }
                    _uiState.update {
                        it.copy(
                            playlistStatsAvailable = true,
                            playlistStatsDuration = res.formatted,
                            playlistStatsTrackCount = res.trackCount,
                            playlistStatsFolders = res.folders,
                            playlistStatsMeta = meta
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            playlistStatsAvailable = false,
                            playlistStatsDuration = "–",
                            playlistStatsFolders = emptyList(),
                            playlistStatsMeta = res.message.ifBlank { "Playlist-Dauer gerade nicht verfügbar" }
                        )
                    }
                }
            } catch (_: Throwable) {
                _uiState.update {
                    it.copy(
                        playlistStatsAvailable = false,
                        playlistStatsDuration = "–",
                        playlistStatsFolders = emptyList(),
                        playlistStatsMeta = "Playlist-Dauer gerade nicht verfügbar"
                    )
                }
            }
        }
    }

    fun kickStreamModerator(reason: String, banDj: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    streamKickBusy = true,
                    streamKickFeedback = null,
                    streamKickFeedbackIsError = false
                )
            }
            try {
                val resp = api.kickStreamModerator(reason, banDj)
                val msg = resp.message.ifBlank { "Moderator wurde getrennt." }
                _uiState.update {
                    it.copy(
                        streamKickBusy = false,
                        streamKickFeedback = msg,
                        streamKickFeedbackIsError = false
                    )
                }
                showMessage(msg, isError = false)
                onSuccess()
            } catch (e: Throwable) {
                val msg = e.message ?: "Kick fehlgeschlagen."
                _uiState.update {
                    it.copy(
                        streamKickBusy = false,
                        streamKickFeedback = msg,
                        streamKickFeedbackIsError = true
                    )
                }
                showMessage(msg, isError = true)
            }
        }
    }

    // --- Schedule ---

    fun loadSchedule() {
        viewModelScope.launch {
            _uiState.update { it.copy(scheduleLoading = true, scheduleError = null) }
            try {
                val resp = api.fetchSchedule()
                _uiState.update { it.copy(scheduleLoading = false, scheduleData = resp) }
            } catch (e: Throwable) {
                _uiState.update { it.copy(scheduleLoading = false, scheduleError = e.message) }
            }
        }
    }

    fun saveShow(
        id: Int?,
        title: String,
        moderatorName: String,
        showDates: List<String>,
        startTime: String,
        endTime: String,
        description: String,
        sortOrder: Int,
        acceptMusicRequests: Boolean,
        isActive: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.saveShow(
                    id, title, moderatorName, showDates, startTime, endTime,
                    description, sortOrder, acceptMusicRequests, isActive
                )
                _uiState.update { it.copy(actionBusy = false, scheduleData = resp) }
                showMessage(resp.message ?: "Sendung wurde gespeichert.")
                onSuccess()
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Sendung konnte nicht gespeichert werden.", isError = true)
            }
        }
    }

    fun toggleShow(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.toggleShow(id)
                _uiState.update { it.copy(actionBusy = false, scheduleData = resp) }
                showMessage(resp.message ?: "Sendungsstatus geändert.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Status konnte nicht geändert werden.", isError = true)
            }
        }
    }

    fun toggleShowMusicRequests(id: Int, enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.toggleShowMusicRequests(id, enabled)
                _uiState.update { it.copy(actionBusy = false, scheduleData = resp) }
                showMessage(resp.message ?: "Musikwunsch-Einstellung geändert.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Änderung fehlgeschlagen.", isError = true)
            }
        }
    }

    fun deleteShow(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.deleteShow(id)
                _uiState.update { it.copy(actionBusy = false, scheduleData = resp) }
                showMessage(resp.message ?: "Sendung gelöscht.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Sendung konnte nicht gelöscht werden.", isError = true)
            }
        }
    }

    // --- Studio ---

    fun loadStudio(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _uiState.update { it.copy(studioLoading = true, studioError = null) }
            try {
                val resp = api.fetchStudio()
                _uiState.update {
                    it.copy(
                        studioLoading = false,
                        studioError = null,
                        studioData = resp,
                        studioLastUpdated = timeFmt.format(Date())
                    )
                }
            } catch (e: Throwable) {
                if (!silent) {
                    _uiState.update { it.copy(studioLoading = false, studioError = e.message) }
                }
            }
        }
    }

    fun toggleStudioMusicRequests(showId: Int, enabled: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.toggleStudioMusicRequests(showId, enabled)
                _uiState.update { it.copy(actionBusy = false, studioData = resp, studioLastUpdated = timeFmt.format(Date())) }
                showMessage(resp.message ?: "Musikwunsch-Einstellung aktualisiert.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Aktion fehlgeschlagen.", isError = true)
            }
        }
    }

    fun acceptMusicRequest(requestId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.acceptMusicRequest(requestId)
                _uiState.update { it.copy(actionBusy = false, studioData = resp) }
                showMessage(resp.message ?: "Musikwunsch angenommen.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Aktion fehlgeschlagen.", isError = true)
            }
        }
    }

    fun deleteMusicRequest(requestId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.deleteMusicRequest(requestId)
                _uiState.update { it.copy(actionBusy = false, studioData = resp) }
                showMessage(resp.message ?: "Musikwunsch gelöscht.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Löschen fehlgeschlagen.", isError = true)
            }
        }
    }

    fun moderateListenerChat(chatId: Int, action: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.moderateListenerChat(chatId, action)
                _uiState.update { it.copy(actionBusy = false, studioData = resp) }
                showMessage(resp.message ?: "Chat-Nachricht aktualisiert.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Chat-Aktion fehlgeschlagen.", isError = true)
            }
        }
    }

    // --- Team ---

    fun loadTeam() {
        viewModelScope.launch {
            _uiState.update { it.copy(teamLoading = true, teamError = null) }
            try {
                val resp = api.fetchTeam()
                _uiState.update { it.copy(teamLoading = false, teamData = resp) }
            } catch (e: Throwable) {
                _uiState.update { it.copy(teamLoading = false, teamError = e.message) }
            }
        }
    }

    fun saveTeamMember(
        id: Int?,
        profileType: String,
        displayName: String,
        selectedRoles: List<String>,
        bio: String,
        sortOrder: Int,
        isActive: Boolean,
        guardianUserId: Int?,
        loginUsername: String,
        loginEmail: String,
        loginPassword: String,
        loginRole: String,
        removeImage: Boolean,
        imageBytes: ByteArray?,
        imageMime: String?,
        imageFilename: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.saveTeamMember(
                    id, profileType, displayName, selectedRoles, bio, sortOrder, isActive,
                    guardianUserId, loginUsername, loginEmail, loginPassword, loginRole,
                    removeImage, imageBytes, imageMime, imageFilename
                )
                _uiState.update { it.copy(actionBusy = false, teamData = resp) }
                showMessage(resp.message ?: "Teammitglied gespeichert.")
                onSuccess()
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Teammitglied konnte nicht gespeichert werden.", isError = true)
            }
        }
    }

    fun toggleTeamMember(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.toggleTeamMember(id)
                _uiState.update { it.copy(actionBusy = false, teamData = resp) }
                showMessage(resp.message ?: "Status geändert.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Status konnte nicht geändert werden.", isError = true)
            }
        }
    }

    fun deleteTeamMember(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.deleteTeamMember(id)
                _uiState.update { it.copy(actionBusy = false, teamData = resp) }
                showMessage(resp.message ?: "Teammitglied gelöscht.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Löschen fehlgeschlagen.", isError = true)
            }
        }
    }

    // --- Applications ---

    fun loadApplications(status: String = _uiState.value.appFilterStatus, query: String = _uiState.value.appSearchQuery) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    applicationsLoading = true,
                    applicationsError = null,
                    appFilterStatus = status,
                    appSearchQuery = query
                )
            }
            try {
                val resp = api.fetchApplications(status, query)
                _uiState.update { it.copy(applicationsLoading = false, applicationsData = resp) }
            } catch (e: Throwable) {
                _uiState.update { it.copy(applicationsLoading = false, applicationsError = e.message) }
            }
        }
    }

    fun updateApplicationStatus(id: Int, newStatus: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.updateApplicationStatus(id, newStatus, _uiState.value.appFilterStatus, _uiState.value.appSearchQuery)
                _uiState.update { it.copy(actionBusy = false, applicationsData = resp) }
                showMessage(resp.message ?: "Status aktualisiert.", isError = resp.mailWarning)
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Status konnte nicht geändert werden.", isError = true)
            }
        }
    }

    fun assignApplication(id: Int, adminId: Int?) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.assignApplication(id, adminId, _uiState.value.appFilterStatus, _uiState.value.appSearchQuery)
                _uiState.update { it.copy(actionBusy = false, applicationsData = resp) }
                showMessage(resp.message ?: "Bearbeiter gespeichert.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Zuordnung fehlgeschlagen.", isError = true)
            }
        }
    }

    fun addApplicationNote(id: Int, note: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.addApplicationNote(id, note, _uiState.value.appFilterStatus, _uiState.value.appSearchQuery)
                _uiState.update { it.copy(actionBusy = false, applicationsData = resp) }
                showMessage(resp.message ?: "Notiz gespeichert.")
                onSuccess()
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Notiz konnte nicht gespeichert werden.", isError = true)
            }
        }
    }

    fun editApplicationNote(id: Int, noteId: Int, note: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.editApplicationNote(id, noteId, note, _uiState.value.appFilterStatus, _uiState.value.appSearchQuery)
                _uiState.update { it.copy(actionBusy = false, applicationsData = resp) }
                showMessage(resp.message ?: "Notiz aktualisiert.")
                onSuccess()
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Notiz konnte nicht aktualisiert werden.", isError = true)
            }
        }
    }

    fun deleteApplicationNote(id: Int, noteId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.deleteApplicationNote(id, noteId, _uiState.value.appFilterStatus, _uiState.value.appSearchQuery)
                _uiState.update { it.copy(actionBusy = false, applicationsData = resp) }
                showMessage(resp.message ?: "Notiz gelöscht.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Notiz konnte nicht gelöscht werden.", isError = true)
            }
        }
    }

    fun deleteApplication(id: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.deleteApplication(id, _uiState.value.appFilterStatus, _uiState.value.appSearchQuery)
                _uiState.update { it.copy(actionBusy = false, applicationsData = resp) }
                showMessage(resp.message ?: "Bewerbung gelöscht.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Löschen fehlgeschlagen.", isError = true)
            }
        }
    }

    // --- Password ---

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.changePassword(currentPassword, newPassword, confirmPassword)
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(resp.message.ifBlank { "Dein Passwort wurde geändert." })
                onSuccess()
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Passwortänderung fehlgeschlagen.", isError = true)
            }
        }
    }

    // --- Users ---

    fun loadUsers() {
        viewModelScope.launch {
            _uiState.update { it.copy(usersLoading = true, usersError = null) }
            try {
                val resp = api.fetchUsers()
                _uiState.update { it.copy(usersLoading = false, usersData = resp) }
            } catch (e: Throwable) {
                _uiState.update { it.copy(usersLoading = false, usersError = e.message) }
            }
        }
    }

    fun createUser(
        username: String,
        displayName: String,
        email: String,
        password: String,
        status: String,
        roleIds: List<Int>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.createUser(username, displayName, email, password, status, roleIds)
                _uiState.update { it.copy(actionBusy = false, usersData = resp) }
                showMessage(resp.message ?: "Benutzerkonto angelegt.")
                onSuccess()
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Anlegen fehlgeschlagen.", isError = true)
            }
        }
    }

    fun updateUser(
        userId: Int,
        username: String,
        displayName: String,
        email: String,
        password: String,
        status: String,
        roleIds: List<Int>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.updateUser(userId, username, displayName, email, password, status, roleIds)
                _uiState.update { it.copy(actionBusy = false, usersData = resp) }
                showMessage(resp.message ?: "Benutzer aktualisiert.")
                onSuccess()
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Aktualisierung fehlgeschlagen.", isError = true)
            }
        }
    }

    fun deleteUser(userId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.deleteUser(userId)
                _uiState.update { it.copy(actionBusy = false, usersData = resp) }
                showMessage(resp.message ?: "Benutzerkonto gelöscht.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Löschen fehlgeschlagen.", isError = true)
            }
        }
    }

    // --- Permissions ---

    fun loadPermissions() {
        viewModelScope.launch {
            _uiState.update { it.copy(permissionsLoading = true, permissionsError = null) }
            try {
                val resp = api.fetchPermissions()
                _uiState.update { it.copy(permissionsLoading = false, permissionsData = resp) }
            } catch (e: Throwable) {
                _uiState.update { it.copy(permissionsLoading = false, permissionsError = e.message) }
            }
        }
    }

    fun saveRolePermissions(roleId: Int, permissionIds: List<Int>) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.saveRolePermissions(roleId, permissionIds)
                _uiState.update { it.copy(actionBusy = false, permissionsData = resp) }
                showMessage(resp.message ?: "Berechtigungen gespeichert.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Speichern fehlgeschlagen.", isError = true)
            }
        }
    }

    // --- Settings & Maintenance ---

    fun loadSettings() {
        viewModelScope.launch {
            _uiState.update { it.copy(settingsLoading = true, settingsError = null) }
            try {
                val resp = api.fetchSettings()
                _uiState.update { it.copy(settingsLoading = false, settingsData = resp) }
            } catch (e: Throwable) {
                _uiState.update { it.copy(settingsLoading = false, settingsError = e.message) }
            }
        }
    }

    fun saveMaintenance(enabled: Boolean, message: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.saveMaintenance(enabled, message)
                _uiState.update { it.copy(actionBusy = false, settingsData = resp) }
                showMessage(resp.message ?: "Wartungseinstellungen gespeichert.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Speichern fehlgeschlagen.", isError = true)
            }
        }
    }

    // --- Database ---

    fun loadDatabase(table: String? = null, page: Int = 1) {
        viewModelScope.launch {
            _uiState.update { it.copy(databaseLoading = true, databaseError = null) }
            try {
                val resp = api.fetchDatabase(table, page)
                _uiState.update { it.copy(databaseLoading = false, databaseData = resp) }
            } catch (e: Throwable) {
                _uiState.update { it.copy(databaseLoading = false, databaseError = e.message) }
            }
        }
    }

    fun createBackup(onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.createBackup()
                _uiState.update { state ->
                    state.copy(
                        actionBusy = false,
                        databaseData = state.databaseData?.copy(backups = resp.backups) ?: resp
                    )
                }
                showMessage(resp.message ?: "Datenbank-Backup erstellt.")
                resp.backup?.name?.let(onCreated)
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Backup fehlgeschlagen.", isError = true)
            }
        }
    }

    fun deleteBackup(filename: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.deleteBackup(filename)
                _uiState.update { state ->
                    state.copy(
                        actionBusy = false,
                        databaseData = state.databaseData?.copy(backups = resp.backups) ?: resp
                    )
                }
                showMessage(resp.message ?: "Backup gelöscht.")
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Löschen fehlgeschlagen.", isError = true)
            }
        }
    }

    fun downloadBackupBytes(filename: String, onLoaded: (ByteArray) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val bytes = api.downloadBackup(filename)
                _uiState.update { it.copy(actionBusy = false) }
                onLoaded(bytes)
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Download fehlgeschlagen.", isError = true)
            }
        }
    }

    fun restoreBackupFromSaved(savedFile: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.restoreBackupFromSaved(savedFile)
                _uiState.update { state ->
                    state.copy(
                        actionBusy = false,
                        databaseData = state.databaseData?.copy(backups = resp.backups) ?: resp
                    )
                }
                showMessage(resp.message ?: "Datenbank wiederhergestellt.")
                loadDatabase()
                onSuccess()
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Wiederherstellung fehlgeschlagen.", isError = true)
            }
        }
    }

    fun restoreBackupFromUpload(bytes: ByteArray, filename: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(actionBusy = true) }
            try {
                val resp = api.restoreBackupFromUpload(bytes, filename)
                _uiState.update { state ->
                    state.copy(
                        actionBusy = false,
                        databaseData = state.databaseData?.copy(backups = resp.backups) ?: resp
                    )
                }
                showMessage(resp.message ?: "Datenbank wiederhergestellt.")
                loadDatabase()
                onSuccess()
            } catch (e: Throwable) {
                _uiState.update { it.copy(actionBusy = false) }
                showMessage(e.message ?: "Wiederherstellung fehlgeschlagen.", isError = true)
            }
        }
    }

    // --- Audit Log ---

    fun loadAuditLog(query: String = _uiState.value.auditQuery) {
        viewModelScope.launch {
            _uiState.update { it.copy(auditLoading = true, auditError = null, auditQuery = query) }
            try {
                val resp = api.fetchAuditLog(query)
                _uiState.update { it.copy(auditLoading = false, auditEntries = resp.entries) }
            } catch (e: Throwable) {
                _uiState.update { it.copy(auditLoading = false, auditError = e.message) }
            }
        }
    }

    fun notifyMessage(message: String, isError: Boolean = false) {
        showMessage(message, isError)
    }
}
