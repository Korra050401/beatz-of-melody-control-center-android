package de.beatzofmelody.controlcenter.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiErrorResponse(
    val ok: Boolean = false,
    val error: String = "",
    val message: String = "",
    @SerialName("csrf_token") val csrfToken: String? = null
)

@Serializable
data class AuthUser(
    val id: Int = 0,
    @SerialName("account_type") val accountType: String = "team",
    @SerialName("display_name") val displayName: String = "",
    val username: String = "",
    val email: String = "",
    @SerialName("role_label") val roleLabel: String = "Teamkonto",
    @SerialName("is_super_admin") val isSuperAdmin: Boolean = false
)

@Serializable
data class AuthResponse(
    val ok: Boolean = true,
    val authenticated: Boolean = false,
    val user: AuthUser? = null,
    val permissions: List<String> = emptyList(),
    @SerialName("is_super_admin") val isSuperAdmin: Boolean = false,
    @SerialName("webmail_url") val webmailUrl: String? = null,
    @SerialName("csrf_token") val csrfToken: String = "",
    val message: String? = null
)

@Serializable
data class ApplicationStats(
    val total: Int = 0,
    @SerialName("new_count") val newCount: Int = 0,
    val reviewing: Int = 0,
    val questions: Int = 0,
    val accepted: Int = 0,
    val rejected: Int = 0,
    @SerialName("my_assigned") val myAssigned: Int? = null,
    val unassigned: Int = 0
)

@Serializable
data class DashboardResponse(
    val ok: Boolean = true,
    val authenticated: Boolean = true,
    val user: AuthUser? = null,
    val permissions: List<String> = emptyList(),
    @SerialName("is_super_admin") val isSuperAdmin: Boolean = false,
    @SerialName("has_control_center_module") val hasControlCenterModule: Boolean = true,
    @SerialName("application_stats") val applicationStats: ApplicationStats? = null,
    @SerialName("stream_kick_configured") val streamKickConfigured: Boolean = false,
    @SerialName("webmail_url") val webmailUrl: String? = null,
    @SerialName("csrf_token") val csrfToken: String = ""
)

@Serializable
data class ListenerCountResponse(
    val available: Boolean = false,
    val listeners: Int = 0,
    val message: String = ""
)

@Serializable
data class PlaylistFolderStat(
    val name: String = "",
    @SerialName("track_count") val trackCount: Int = 0,
    @SerialName("total_seconds") val totalSeconds: Int = 0,
    val formatted: String = ""
)

@Serializable
data class PlaylistStatsResponse(
    val available: Boolean = false,
    @SerialName("track_count") val trackCount: Int = 0,
    @SerialName("total_seconds") val totalSeconds: Int = 0,
    val formatted: String = "",
    val folders: List<PlaylistFolderStat> = emptyList(),
    @SerialName("updated_at") val updatedAt: String = "",
    val message: String = ""
)

@Serializable
data class StreamKickResponse(
    val ok: Boolean = false,
    val kicked: Boolean = false,
    val banned: Boolean = false,
    @SerialName("dj_username") val djUsername: String = "",
    @SerialName("dj_display_name") val djDisplayName: String = "",
    val message: String = ""
)

// --- Schedule ---

@Serializable
data class SchedulePermissions(
    val create: Boolean = false,
    val edit: Boolean = false,
    val status: Boolean = false,
    val delete: Boolean = false,
    @SerialName("music_requests") val musicRequests: Boolean = false,
    @SerialName("manage_all") val manageAll: Boolean = false
)

@Serializable
data class ScheduleShow(
    val id: Int = 0,
    val title: String = "",
    val description: String = "",
    @SerialName("moderator_name") val moderatorName: String = "",
    @SerialName("show_date") val showDate: String = "",
    val weekday: Int = 0,
    @SerialName("start_time") val startTime: String = "",
    @SerialName("end_time") val endTime: String = "",
    @SerialName("is_active") val isActive: Boolean = false,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("accept_music_requests") val acceptMusicRequests: Boolean = false,
    @SerialName("created_by_user_id") val createdByUserId: Int? = null
)

@Serializable
data class ScheduleResponse(
    val ok: Boolean = true,
    val shows: List<ScheduleShow> = emptyList(),
    @SerialName("moderator_options") val moderatorOptions: List<String> = emptyList(),
    @SerialName("owner_display_name") val ownerDisplayName: String = "",
    @SerialName("can_select_moderator") val canSelectModerator: Boolean = false,
    val permissions: SchedulePermissions = SchedulePermissions(),
    @SerialName("csrf_token") val csrfToken: String = "",
    val message: String? = null
)

// --- Studio ---

@Serializable
data class StudioShow(
    val id: Int = 0,
    val title: String = "",
    @SerialName("moderator_name") val moderatorName: String = "",
    @SerialName("show_date") val showDate: String = "",
    @SerialName("start_time") val startTime: String = "",
    @SerialName("end_time") val endTime: String = "",
    @SerialName("accept_music_requests") val acceptMusicRequests: Boolean = true
)

@Serializable
data class StudioMusicRequest(
    val id: Int = 0,
    @SerialName("show_id") val showId: Int? = null,
    val artist: String = "",
    @SerialName("song_title") val songTitle: String = "",
    @SerialName("listener_name") val listenerName: String = "",
    val message: String = "",
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("show_title") val showTitle: String? = null
)

@Serializable
data class StudioListenerChatItem(
    val id: Int = 0,
    val nickname: String = "",
    val message: String = "",
    val status: String = "visible",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class StudioResponse(
    val ok: Boolean = true,
    @SerialName("schedule_error") val scheduleError: Boolean = false,
    @SerialName("is_live") val isLive: Boolean = false,
    @SerialName("live_status_available") val liveStatusAvailable: Boolean = true,
    @SerialName("is_assigned_now") val isAssignedNow: Boolean = false,
    @SerialName("current_show") val currentShow: StudioShow? = null,
    @SerialName("next_show") val nextShow: StudioShow? = null,
    @SerialName("next_start") val nextStart: String? = null,
    @SerialName("can_manage_all_requests") val canManageAllRequests: Boolean = false,
    @SerialName("can_see_own_requests") val canSeeOwnRequests: Boolean = false,
    @SerialName("can_manage_listener_chat") val canManageListenerChat: Boolean = false,
    @SerialName("can_kick_stream") val canKickStream: Boolean = false,
    @SerialName("stream_kick_configured") val streamKickConfigured: Boolean = false,
    @SerialName("music_requests_error") val musicRequestsError: String? = null,
    @SerialName("music_requests") val musicRequests: List<StudioMusicRequest> = emptyList(),
    @SerialName("listener_chat_error") val listenerChatError: String? = null,
    @SerialName("listener_chat") val listenerChat: List<StudioListenerChatItem> = emptyList(),
    @SerialName("csrf_token") val csrfToken: String = "",
    val message: String? = null
)

// --- Team ---

@Serializable
data class LoginRoleOption(
    @SerialName("role_key") val roleKey: String = "",
    val name: String = ""
)

@Serializable
data class GuardianAccountOption(
    val id: Int = 0,
    val username: String = "",
    @SerialName("display_name") val displayName: String = ""
)

@Serializable
data class TeamMemberItem(
    val id: Int = 0,
    @SerialName("display_name") val displayName: String = "",
    val role: String = "",
    val roles: List<String> = emptyList(),
    val bio: String = "",
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("user_id") val userId: Int? = null,
    @SerialName("guardian_user_id") val guardianUserId: Int? = null,
    @SerialName("guardian_name") val guardianName: String? = null,
    @SerialName("is_child_profile") val isChildProfile: Boolean = false
)

@Serializable
data class TeamResponse(
    val ok: Boolean = true,
    @SerialName("available_roles") val availableRoles: List<String> = emptyList(),
    @SerialName("login_roles") val loginRoles: List<LoginRoleOption> = emptyList(),
    @SerialName("guardian_accounts") val guardianAccounts: List<GuardianAccountOption> = emptyList(),
    val members: List<TeamMemberItem> = emptyList(),
    @SerialName("csrf_token") val csrfToken: String = "",
    val message: String? = null
)

// --- Applications ---

@Serializable
data class ApplicationHistoryItem(
    @SerialName("old_status") val oldStatus: String = "",
    @SerialName("new_status") val newStatus: String = "",
    @SerialName("changed_at") val changedAt: String = ""
)

@Serializable
data class ApplicationNoteItem(
    val id: Int = 0,
    val note: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AdminAccountOption(
    val id: Int = 0,
    @SerialName("display_name") val displayName: String = ""
)

@Serializable
data class ApplicationItem(
    val id: Int = 0,
    @SerialName("full_name") val fullName: String = "",
    val email: String = "",
    val age: String? = null,
    val experience: String? = null,
    @SerialName("desired_role") val desiredRole: String = "",
    @SerialName("show_idea") val showIdea: String = "",
    @SerialName("music_genres") val musicGenres: String = "",
    val availability: String = "",
    @SerialName("technical_setup") val technicalSetup: String = "",
    @SerialName("guardian_name") val guardianName: String = "",
    @SerialName("guardian_email") val guardianEmail: String = "",
    @SerialName("guardian_consent") val guardianConsent: Boolean = false,
    val message: String = "",
    val status: String = "Neu",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("assigned_admin_id") val assignedAdminId: Int? = null,
    val history: List<ApplicationHistoryItem> = emptyList(),
    val notes: List<ApplicationNoteItem> = emptyList()
)

@Serializable
data class ApplicationsResponse(
    val ok: Boolean = true,
    val statuses: List<String> = emptyList(),
    @SerialName("total_applications") val totalApplications: Int = 0,
    @SerialName("status_counts") val statusCounts: Map<String, Int> = emptyMap(),
    val admins: List<AdminAccountOption> = emptyList(),
    val applications: List<ApplicationItem> = emptyList(),
    @SerialName("csrf_token") val csrfToken: String = "",
    val message: String? = null,
    @SerialName("mail_warning") val mailWarning: Boolean = false
)

// --- Password ---

@Serializable
data class SimpleActionResponse(
    val ok: Boolean = true,
    val message: String = "",
    @SerialName("csrf_token") val csrfToken: String? = null
)

// --- Users ---

@Serializable
data class AssignableRole(
    val id: Int = 0,
    @SerialName("role_key") val roleKey: String = "",
    val name: String = ""
)

@Serializable
data class UserAccountItem(
    val id: Int = 0,
    val username: String = "",
    @SerialName("display_name") val displayName: String = "",
    val email: String = "",
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("last_login") val lastLogin: String? = null,
    @SerialName("role_ids") val roleIds: List<Int> = emptyList(),
    @SerialName("role_names") val roleNames: String = "",
    @SerialName("has_protected_role") val hasProtectedRole: Boolean = false,
    @SerialName("can_edit") val canEdit: Boolean = true,
    @SerialName("can_delete") val canDelete: Boolean = true
)

@Serializable
data class UsersResponse(
    val ok: Boolean = true,
    @SerialName("is_super_admin") val isSuperAdmin: Boolean = false,
    @SerialName("assignable_roles") val assignableRoles: List<AssignableRole> = emptyList(),
    val users: List<UserAccountItem> = emptyList(),
    @SerialName("csrf_token") val csrfToken: String = "",
    val message: String? = null
)

// --- Permissions ---

@Serializable
data class RolePermissionsItem(
    val id: Int = 0,
    @SerialName("role_key") val roleKey: String = "",
    val name: String = "",
    val description: String = "",
    val protected: Boolean = false,
    @SerialName("permission_ids") val permissionIds: List<Int> = emptyList()
)

@Serializable
data class PermissionDefinition(
    val id: Int = 0,
    @SerialName("permission_key") val permissionKey: String = "",
    val name: String = "",
    val description: String = "",
    val locked: Boolean = false
)

@Serializable
data class PermissionsResponse(
    val ok: Boolean = true,
    @SerialName("is_super_admin") val isSuperAdmin: Boolean = false,
    val roles: List<RolePermissionsItem> = emptyList(),
    val permissions: List<PermissionDefinition> = emptyList(),
    @SerialName("csrf_token") val csrfToken: String = "",
    val message: String? = null
)

// --- Settings ---

@Serializable
data class MaintenanceSettings(
    val enabled: Boolean = false,
    val message: String = "Wir sind gleich wieder für dich da.",
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("updated_by") val updatedBy: String? = null
)

@Serializable
data class SecurityInfoItem(
    val label: String = "",
    val value: String = ""
)

@Serializable
data class SettingsResponse(
    val ok: Boolean = true,
    @SerialName("is_super_admin") val isSuperAdmin: Boolean = false,
    val maintenance: MaintenanceSettings = MaintenanceSettings(),
    @SerialName("security_info") val securityInfo: List<SecurityInfoItem> = emptyList(),
    @SerialName("csrf_token") val csrfToken: String = "",
    val message: String? = null
)

// --- Database ---

@Serializable
data class DatabaseTableInfo(
    val name: String = "",
    val type: String = "BASE TABLE"
)

@Serializable
data class DatabaseBackupItem(
    val name: String = "",
    val size: Long = 0L,
    val time: Long = 0L
)

@Serializable
data class DatabaseColumnInfo(
    val field: String = "",
    val type: String = "",
    @SerialName("is_primary") val isPrimary: Boolean = false
)

@Serializable
data class DatabaseTableData(
    val name: String = "",
    val columns: List<DatabaseColumnInfo> = emptyList(),
    val rows: List<List<String>> = emptyList(),
    @SerialName("total_rows") val totalRows: Int = 0,
    val page: Int = 1,
    @SerialName("last_page") val lastPage: Int = 1,
    @SerialName("page_size") val pageSize: Int = 50
)

@Serializable
data class DatabaseResponse(
    val ok: Boolean = true,
    @SerialName("database_name") val databaseName: String = "",
    @SerialName("is_super_admin") val isSuperAdmin: Boolean = false,
    val tables: List<DatabaseTableInfo> = emptyList(),
    val backups: List<DatabaseBackupItem> = emptyList(),
    @SerialName("selected_table") val selectedTable: DatabaseTableData? = null,
    val backup: DatabaseBackupItem? = null,
    @SerialName("csrf_token") val csrfToken: String = "",
    val message: String? = null
)

// --- Audit Log ---

@Serializable
data class AuditLogEntry(
    val id: Int = 0,
    @SerialName("actor_name") val actorName: String = "",
    @SerialName("event_key") val eventKey: String = "",
    val description: String = "",
    @SerialName("target_type") val targetType: String? = null,
    @SerialName("target_id") val targetId: Int? = null,
    @SerialName("ip_address") val ipAddress: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AuditLogResponse(
    val ok: Boolean = true,
    val entries: List<AuditLogEntry> = emptyList(),
    val total: Int = 0
)
