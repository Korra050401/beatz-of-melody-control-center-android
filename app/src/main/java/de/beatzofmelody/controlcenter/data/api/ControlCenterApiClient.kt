package de.beatzofmelody.controlcenter.data.api

import android.content.Context
import de.beatzofmelody.controlcenter.BuildConfig
import de.beatzofmelody.controlcenter.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(
    val statusCode: Int,
    val errorCode: String,
    override val message: String
) : IOException(message)

class ControlCenterApiClient(
    context: Context,
    private val onSessionExpired: () -> Unit = {}
) {
    private val baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')
    val cookieJar = PersistentCookieJar(context)

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Volatile
    private var csrfToken: String = ""

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun resolveAbsoluteUrl(path: String): String {
        if (path.isBlank()) return ""
        if (path.startsWith("http://") || path.startsWith("https://")) return path
        val clean = if (path.startsWith("/")) path else "/$path"
        return "$baseUrl$clean"
    }

    // --- Auth ---

    suspend fun fetchAuth(): AuthResponse {
        val resp: AuthResponse = getJson("/admin/api/auth")
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun login(identifier: String, password: String, rememberMe: Boolean): AuthResponse {
        if (csrfToken.isBlank()) {
            fetchAuth()
        }
        val body = JsonObject(
            mapOf(
                "action" to JsonPrimitive("login"),
                "identifier" to JsonPrimitive(identifier),
                "password" to JsonPrimitive(password),
                "remember_me" to JsonPrimitive(rememberMe),
                "csrf_token" to JsonPrimitive(csrfToken)
            )
        )
        val resp: AuthResponse = postJson("/admin/api/auth", body, retryOnCsrf = true, triggerUnauthorizedCallback = false)
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun logout(): AuthResponse {
        val body = JsonObject(
            mapOf(
                "action" to JsonPrimitive("logout"),
                "csrf_token" to JsonPrimitive(csrfToken)
            )
        )
        return try {
            val resp: AuthResponse = postJson("/admin/api/auth", body, retryOnCsrf = true, triggerUnauthorizedCallback = false)
            if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
            cookieJar.clearAll()
            resp
        } catch (e: Throwable) {
            cookieJar.clearAll()
            throw e
        }
    }

    // --- Dashboard, Listener Count, Playlist Stats & Stream Kick ---

    suspend fun fetchDashboard(): DashboardResponse {
        val resp: DashboardResponse = getJson("/admin/api/dashboard")
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun fetchListenerCount(): ListenerCountResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$baseUrl/admin/listener-count")
            .header("Accept", "application/json")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (response.code == 401) {
                onSessionExpired()
                throw ApiException(401, "not_authenticated", "Sitzung abgelaufen.")
            }
            try {
                json.decodeFromString<ListenerCountResponse>(raw)
            } catch (_: Throwable) {
                ListenerCountResponse(available = false, listeners = 0, message = "Hörerzahl gerade nicht verfügbar")
            }
        }
    }

    suspend fun fetchPlaylistStats(): PlaylistStatsResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$baseUrl/admin/playlist-stats")
            .header("Accept", "application/json")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (response.code == 401) {
                onSessionExpired()
                throw ApiException(401, "not_authenticated", "Sitzung abgelaufen.")
            }
            try {
                json.decodeFromString<PlaylistStatsResponse>(raw)
            } catch (_: Throwable) {
                PlaylistStatsResponse(available = false, message = "Playlist-Dauer gerade nicht verfügbar")
            }
        }
    }

    suspend fun kickStreamModerator(reason: String, banDj: Boolean): StreamKickResponse = withContext(Dispatchers.IO) {
        if (csrfToken.isBlank()) {
            runCatching { fetchAuth() }
        }

        fun executeKick(): Pair<Int, String> {
            val form = FormBody.Builder()
                .add("csrf", csrfToken)
                .add("reason", reason.trim().take(200))
                .add("ban_dj", if (banDj) "1" else "0")
                .add("response_mode", "json")
                .build()
            val request = Request.Builder()
                .url("$baseUrl/admin/stream-kick")
                .header("Accept", "application/json")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("X-CSRF-Token", csrfToken)
                .post(form)
                .build()
            return httpClient.newCall(request).execute().use { response ->
                response.code to (response.body?.string().orEmpty())
            }
        }

        var (code, raw) = executeKick()
        if (code == 419) {
            val err = runCatching { json.decodeFromString<ApiErrorResponse>(raw) }.getOrNull()
            val refreshed = err?.csrfToken
            if (!refreshed.isNullOrBlank()) {
                csrfToken = refreshed
            } else {
                runCatching { fetchAuth() }
            }
            val retry = executeKick()
            code = retry.first
            raw = retry.second
        }

        if (code == 401) {
            onSessionExpired()
            throw ApiException(401, "not_authenticated", "Sitzung abgelaufen. Bitte erneut anmelden.")
        }

        val parsed = runCatching { json.decodeFromString<StreamKickResponse>(raw) }.getOrNull()
        if (code in 200..299 && parsed != null && parsed.ok) {
            return@withContext parsed
        }
        val msg = parsed?.message?.takeIf { it.isNotBlank() } ?: parseApiError(code, raw).message
        throw ApiException(code, "stream_kick_failed", msg)
    }

    // --- Schedule ---

    suspend fun fetchSchedule(): ScheduleResponse {
        val resp: ScheduleResponse = getJson("/admin/api/schedule")
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun saveShow(
        id: Int?,
        title: String,
        moderatorName: String,
        showDates: List<String>,
        startTime: String,
        endTime: String,
        description: String,
        sortOrder: Int,
        acceptMusicRequests: Boolean,
        isActive: Boolean
    ): ScheduleResponse {
        val fields = mutableMapOf<String, JsonElement>(
            "action" to JsonPrimitive("save"),
            "title" to JsonPrimitive(title),
            "moderator_name" to JsonPrimitive(moderatorName),
            "show_dates" to JsonArray(showDates.map { JsonPrimitive(it) }),
            "start_time" to JsonPrimitive(startTime),
            "end_time" to JsonPrimitive(endTime),
            "description" to JsonPrimitive(description),
            "sort_order" to JsonPrimitive(sortOrder),
            "accept_music_requests" to JsonPrimitive(acceptMusicRequests),
            "is_active" to JsonPrimitive(isActive)
        )
        if (id != null && id > 0) fields["id"] = JsonPrimitive(id)
        val resp: ScheduleResponse = postJson("/admin/api/schedule", JsonObject(fields))
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun toggleShow(id: Int): ScheduleResponse {
        val resp: ScheduleResponse = postJson(
            "/admin/api/schedule",
            JsonObject(mapOf("action" to JsonPrimitive("toggle"), "id" to JsonPrimitive(id)))
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun toggleShowMusicRequests(id: Int, enabled: Boolean): ScheduleResponse {
        val resp: ScheduleResponse = postJson(
            "/admin/api/schedule",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("music_requests"),
                    "id" to JsonPrimitive(id),
                    "accept_music_requests" to JsonPrimitive(enabled)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun deleteShow(id: Int): ScheduleResponse {
        val resp: ScheduleResponse = postJson(
            "/admin/api/schedule",
            JsonObject(mapOf("action" to JsonPrimitive("delete"), "id" to JsonPrimitive(id)))
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    // --- Studio ---

    suspend fun fetchStudio(): StudioResponse {
        val resp: StudioResponse = getJson("/admin/api/studio")
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun toggleStudioMusicRequests(showId: Int, enabled: Boolean): StudioResponse {
        val resp: StudioResponse = postJson(
            "/admin/api/studio",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("toggle_music_requests"),
                    "show_id" to JsonPrimitive(showId),
                    "enabled" to JsonPrimitive(enabled)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun acceptMusicRequest(requestId: Int): StudioResponse {
        val resp: StudioResponse = postJson(
            "/admin/api/studio",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("music_request_accept"),
                    "request_id" to JsonPrimitive(requestId)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun deleteMusicRequest(requestId: Int): StudioResponse {
        val resp: StudioResponse = postJson(
            "/admin/api/studio",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("music_request_delete"),
                    "request_id" to JsonPrimitive(requestId)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun moderateListenerChat(chatId: Int, action: String): StudioResponse {
        val resp: StudioResponse = postJson(
            "/admin/api/studio",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive(action),
                    "chat_id" to JsonPrimitive(chatId)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    // --- Team ---

    suspend fun fetchTeam(): TeamResponse {
        val resp: TeamResponse = getJson("/admin/api/team")
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun saveTeamMember(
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
        imageFilename: String?
    ): TeamResponse {
        val resp: TeamResponse = postMultipart("/admin/api/team") { builder ->
            builder.addFormDataPart("action", "save")
            if (id != null && id > 0) builder.addFormDataPart("id", id.toString())
            builder.addFormDataPart("profile_type", profileType)
            builder.addFormDataPart("display_name", displayName)
            builder.addFormDataPart(
                "roles",
                JsonArray(selectedRoles.map { JsonPrimitive(it) }).toString()
            )
            builder.addFormDataPart("bio", bio)
            builder.addFormDataPart("sort_order", sortOrder.toString())
            builder.addFormDataPart("is_active", if (isActive) "1" else "0")
            if (guardianUserId != null && guardianUserId > 0) {
                builder.addFormDataPart("guardian_user_id", guardianUserId.toString())
            }
            if (loginUsername.isNotBlank()) builder.addFormDataPart("login_username", loginUsername)
            if (loginEmail.isNotBlank()) builder.addFormDataPart("login_email", loginEmail)
            if (loginPassword.isNotEmpty()) builder.addFormDataPart("login_password", loginPassword)
            if (loginRole.isNotBlank()) builder.addFormDataPart("login_role", loginRole)
            if (removeImage) builder.addFormDataPart("remove_image", "1")
            if (imageBytes != null && imageBytes.isNotEmpty()) {
                val mime = (imageMime ?: "image/jpeg").toMediaType()
                val fileName = imageFilename?.takeIf { it.isNotBlank() } ?: "profile.jpg"
                builder.addFormDataPart("profile_image", fileName, imageBytes.toRequestBody(mime))
            }
        }
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun toggleTeamMember(id: Int): TeamResponse {
        val resp: TeamResponse = postJson(
            "/admin/api/team",
            JsonObject(mapOf("action" to JsonPrimitive("toggle"), "id" to JsonPrimitive(id)))
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun deleteTeamMember(id: Int): TeamResponse {
        val resp: TeamResponse = postJson(
            "/admin/api/team",
            JsonObject(mapOf("action" to JsonPrimitive("delete"), "id" to JsonPrimitive(id)))
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    // --- Applications ---

    suspend fun fetchApplications(status: String = "", query: String = ""): ApplicationsResponse {
        val urlBuilder = "$baseUrl/admin/api/applications".toHttpUrl().newBuilder()
        if (status.isNotBlank()) urlBuilder.addQueryParameter("status", status)
        if (query.isNotBlank()) urlBuilder.addQueryParameter("q", query)
        val resp: ApplicationsResponse = getJsonAbsolute(urlBuilder.build().toString())
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun updateApplicationStatus(
        id: Int,
        newStatus: String,
        filterStatus: String,
        filterQuery: String
    ): ApplicationsResponse {
        val resp: ApplicationsResponse = postJson(
            "/admin/api/applications",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("status"),
                    "id" to JsonPrimitive(id),
                    "status" to JsonPrimitive(newStatus),
                    "filter_status" to JsonPrimitive(filterStatus),
                    "filter_q" to JsonPrimitive(filterQuery)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun assignApplication(
        id: Int,
        assignedAdminId: Int?,
        filterStatus: String,
        filterQuery: String
    ): ApplicationsResponse {
        val resp: ApplicationsResponse = postJson(
            "/admin/api/applications",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("assign"),
                    "id" to JsonPrimitive(id),
                    "assigned_admin_id" to JsonPrimitive(assignedAdminId ?: 0),
                    "filter_status" to JsonPrimitive(filterStatus),
                    "filter_q" to JsonPrimitive(filterQuery)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun addApplicationNote(
        id: Int,
        note: String,
        filterStatus: String,
        filterQuery: String
    ): ApplicationsResponse {
        val resp: ApplicationsResponse = postJson(
            "/admin/api/applications",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("note"),
                    "id" to JsonPrimitive(id),
                    "note" to JsonPrimitive(note),
                    "filter_status" to JsonPrimitive(filterStatus),
                    "filter_q" to JsonPrimitive(filterQuery)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun editApplicationNote(
        id: Int,
        noteId: Int,
        note: String,
        filterStatus: String,
        filterQuery: String
    ): ApplicationsResponse {
        val resp: ApplicationsResponse = postJson(
            "/admin/api/applications",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("edit_note"),
                    "id" to JsonPrimitive(id),
                    "note_id" to JsonPrimitive(noteId),
                    "note" to JsonPrimitive(note),
                    "filter_status" to JsonPrimitive(filterStatus),
                    "filter_q" to JsonPrimitive(filterQuery)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun deleteApplicationNote(
        id: Int,
        noteId: Int,
        filterStatus: String,
        filterQuery: String
    ): ApplicationsResponse {
        val resp: ApplicationsResponse = postJson(
            "/admin/api/applications",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("delete_note"),
                    "id" to JsonPrimitive(id),
                    "note_id" to JsonPrimitive(noteId),
                    "filter_status" to JsonPrimitive(filterStatus),
                    "filter_q" to JsonPrimitive(filterQuery)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun deleteApplication(
        id: Int,
        filterStatus: String,
        filterQuery: String
    ): ApplicationsResponse {
        val resp: ApplicationsResponse = postJson(
            "/admin/api/applications",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("delete"),
                    "id" to JsonPrimitive(id),
                    "filter_status" to JsonPrimitive(filterStatus),
                    "filter_q" to JsonPrimitive(filterQuery)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    // --- Password ---

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): SimpleActionResponse {
        val resp: SimpleActionResponse = postJson(
            "/admin/api/password",
            JsonObject(
                mapOf(
                    "current_password" to JsonPrimitive(currentPassword),
                    "new_password" to JsonPrimitive(newPassword),
                    "confirm_password" to JsonPrimitive(confirmPassword)
                )
            )
        )
        if (!resp.csrfToken.isNullOrBlank()) csrfToken = resp.csrfToken
        return resp
    }

    // --- Users ---

    suspend fun fetchUsers(): UsersResponse {
        val resp: UsersResponse = getJson("/admin/api/users")
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun createUser(
        username: String,
        displayName: String,
        email: String,
        password: String,
        status: String,
        roleIds: List<Int>
    ): UsersResponse {
        val resp: UsersResponse = postJson(
            "/admin/api/users",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("create"),
                    "username" to JsonPrimitive(username),
                    "display_name" to JsonPrimitive(displayName),
                    "email" to JsonPrimitive(email),
                    "password" to JsonPrimitive(password),
                    "status" to JsonPrimitive(status),
                    "roles" to JsonArray(roleIds.map { JsonPrimitive(it) })
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun updateUser(
        userId: Int,
        username: String,
        displayName: String,
        email: String,
        password: String,
        status: String,
        roleIds: List<Int>
    ): UsersResponse {
        val resp: UsersResponse = postJson(
            "/admin/api/users",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("update"),
                    "user_id" to JsonPrimitive(userId),
                    "username" to JsonPrimitive(username),
                    "display_name" to JsonPrimitive(displayName),
                    "email" to JsonPrimitive(email),
                    "password" to JsonPrimitive(password),
                    "status" to JsonPrimitive(status),
                    "roles" to JsonArray(roleIds.map { JsonPrimitive(it) })
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun deleteUser(userId: Int): UsersResponse {
        val resp: UsersResponse = postJson(
            "/admin/api/users",
            JsonObject(mapOf("action" to JsonPrimitive("delete"), "user_id" to JsonPrimitive(userId)))
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    // --- Permissions ---

    suspend fun fetchPermissions(): PermissionsResponse {
        val resp: PermissionsResponse = getJson("/admin/api/permissions")
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun saveRolePermissions(roleId: Int, permissionIds: List<Int>): PermissionsResponse {
        val resp: PermissionsResponse = postJson(
            "/admin/api/permissions",
            JsonObject(
                mapOf(
                    "role_id" to JsonPrimitive(roleId),
                    "permissions" to JsonArray(permissionIds.map { JsonPrimitive(it) })
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    // --- Settings & Maintenance ---

    suspend fun fetchSettings(): SettingsResponse {
        val resp: SettingsResponse = getJson("/admin/api/settings")
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun saveMaintenance(enabled: Boolean, message: String): SettingsResponse {
        val resp: SettingsResponse = postJson(
            "/admin/api/settings",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("save_maintenance"),
                    "maintenance_enabled" to JsonPrimitive(enabled),
                    "maintenance_message" to JsonPrimitive(message)
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    // --- Database ---

    suspend fun fetchDatabase(table: String? = null, page: Int = 1): DatabaseResponse {
        val urlBuilder = "$baseUrl/admin/api/database".toHttpUrl().newBuilder()
        if (!table.isNullOrBlank()) {
            urlBuilder.addQueryParameter("table", table)
            urlBuilder.addQueryParameter("p", page.toString())
        }
        val resp: DatabaseResponse = getJsonAbsolute(urlBuilder.build().toString())
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun createBackup(): DatabaseResponse {
        val resp: DatabaseResponse = postJson(
            "/admin/api/database",
            JsonObject(mapOf("action" to JsonPrimitive("create_backup")))
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun deleteBackup(filename: String): DatabaseResponse {
        val resp: DatabaseResponse = postJson(
            "/admin/api/database",
            JsonObject(mapOf("action" to JsonPrimitive("delete_backup"), "file" to JsonPrimitive(filename)))
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun downloadBackup(filename: String): ByteArray = withContext(Dispatchers.IO) {
        val url = "$baseUrl/admin/api/database".toHttpUrl().newBuilder()
            .addQueryParameter("download", filename)
            .build()
        val request = Request.Builder().url(url).get().build()
        httpClient.newCall(request).execute().use { response ->
            if (response.code == 401) {
                onSessionExpired()
                throw ApiException(401, "not_authenticated", "Sitzung abgelaufen.")
            }
            if (!response.isSuccessful) {
                val raw = response.body?.string().orEmpty()
                throw parseApiError(response.code, raw)
            }
            response.body?.bytes() ?: throw ApiException(500, "empty_body", "Backup-Datei war leer.")
        }
    }

    suspend fun restoreBackupFromSaved(savedFile: String): DatabaseResponse {
        val resp: DatabaseResponse = postJson(
            "/admin/api/database",
            JsonObject(
                mapOf(
                    "action" to JsonPrimitive("restore_backup"),
                    "saved_file" to JsonPrimitive(savedFile),
                    "confirm_restore" to JsonPrimitive("yes")
                )
            )
        )
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    suspend fun restoreBackupFromUpload(bytes: ByteArray, filename: String): DatabaseResponse {
        val resp: DatabaseResponse = postMultipart("/admin/api/database") { builder ->
            builder.addFormDataPart("action", "restore_backup")
            builder.addFormDataPart("confirm_restore", "yes")
            builder.addFormDataPart(
                "backup",
                filename.ifBlank { "backup.sql" },
                bytes.toRequestBody("application/sql".toMediaType())
            )
        }
        if (resp.csrfToken.isNotBlank()) csrfToken = resp.csrfToken
        return resp
    }

    // --- Audit Log ---

    suspend fun fetchAuditLog(query: String = ""): AuditLogResponse {
        val urlBuilder = "$baseUrl/admin/api/audit-log".toHttpUrl().newBuilder()
        if (query.isNotBlank()) urlBuilder.addQueryParameter("q", query)
        return getJsonAbsolute(urlBuilder.build().toString())
    }

    // --- Internal HTTP Helpers ---

    private suspend inline fun <reified T> getJson(path: String): T =
        getJsonAbsolute("$baseUrl$path")

    private suspend inline fun <reified T> getJsonAbsolute(url: String): T = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (response.code == 401) {
                onSessionExpired()
                throw ApiException(401, "not_authenticated", "Sitzung abgelaufen. Bitte erneut anmelden.")
            }
            if (!response.isSuccessful) {
                throw parseApiError(response.code, raw)
            }
            json.decodeFromString<T>(raw)
        }
    }

    private suspend fun executePostJsonRaw(path: String, body: JsonObject): Pair<Int, String> {
        val request = Request.Builder()
            .url("$baseUrl$path")
            .header("Accept", "application/json")
            .header("X-CSRF-Token", csrfToken)
            .post(body.toString().toRequestBody(jsonMediaType))
            .build()
        return httpClient.newCall(request).execute().use { response ->
            response.code to (response.body?.string().orEmpty())
        }
    }

    private suspend fun postJsonRaw(
        path: String,
        body: JsonObject,
        retryOnCsrf: Boolean,
        triggerUnauthorizedCallback: Boolean
    ): String = withContext(Dispatchers.IO) {
        var (code, raw) = executePostJsonRaw(path, body)
        if (code == 419 && retryOnCsrf) {
            val err = runCatching { json.decodeFromString<ApiErrorResponse>(raw) }.getOrNull()
            val refreshed = err?.csrfToken
            if (!refreshed.isNullOrBlank()) {
                csrfToken = refreshed
            } else {
                runCatching { fetchAuth() }
            }
            val retry = executePostJsonRaw(path, body)
            code = retry.first
            raw = retry.second
        }

        if (code == 401 && triggerUnauthorizedCallback) {
            onSessionExpired()
            throw ApiException(401, "not_authenticated", "Sitzung abgelaufen. Bitte erneut anmelden.")
        }
        if (code !in 200..299) {
            throw parseApiError(code, raw)
        }
        raw
    }

    private suspend inline fun <reified T> postJson(
        path: String,
        body: JsonObject,
        retryOnCsrf: Boolean = true,
        triggerUnauthorizedCallback: Boolean = true
    ): T {
        val raw = postJsonRaw(path, body, retryOnCsrf, triggerUnauthorizedCallback)
        return json.decodeFromString<T>(raw)
    }

    private suspend fun executePostMultipartRaw(
        path: String,
        configure: (MultipartBody.Builder) -> Unit
    ): Pair<Int, String> {
        val multipart = MultipartBody.Builder().setType(MultipartBody.FORM)
        multipart.addFormDataPart("csrf", csrfToken)
        configure(multipart)
        val request = Request.Builder()
            .url("$baseUrl$path")
            .header("Accept", "application/json")
            .header("X-CSRF-Token", csrfToken)
            .post(multipart.build())
            .build()
        return httpClient.newCall(request).execute().use { response ->
            response.code to (response.body?.string().orEmpty())
        }
    }

    private suspend fun postMultipartRaw(
        path: String,
        retryOnCsrf: Boolean,
        configure: (MultipartBody.Builder) -> Unit
    ): String = withContext(Dispatchers.IO) {
        var (code, raw) = executePostMultipartRaw(path, configure)
        if (code == 419 && retryOnCsrf) {
            val err = runCatching { json.decodeFromString<ApiErrorResponse>(raw) }.getOrNull()
            val refreshed = err?.csrfToken
            if (!refreshed.isNullOrBlank()) {
                csrfToken = refreshed
            } else {
                runCatching { fetchAuth() }
            }
            val retry = executePostMultipartRaw(path, configure)
            code = retry.first
            raw = retry.second
        }

        if (code == 401) {
            onSessionExpired()
            throw ApiException(401, "not_authenticated", "Sitzung abgelaufen. Bitte erneut anmelden.")
        }
        if (code !in 200..299) {
            throw parseApiError(code, raw)
        }
        raw
    }

    private suspend inline fun <reified T> postMultipart(
        path: String,
        retryOnCsrf: Boolean = true,
        noinline configure: (MultipartBody.Builder) -> Unit
    ): T {
        val raw = postMultipartRaw(path, retryOnCsrf, configure)
        return json.decodeFromString<T>(raw)
    }

    private fun parseApiError(code: Int, raw: String): ApiException {
        val parsed = runCatching { json.decodeFromString<ApiErrorResponse>(raw) }.getOrNull()
        if (parsed != null) {
            if (!parsed.csrfToken.isNullOrBlank()) {
                csrfToken = parsed.csrfToken
            }
            val msg = parsed.message.ifBlank {
                when (code) {
                    403 -> "Du hast keine Berechtigung für diese Aktion."
                    404 -> "Der angeforderte Eintrag wurde nicht gefunden."
                    419 -> "Sicherheitstoken abgelaufen. Bitte erneut versuchen."
                    429 -> "Zu viele Anfragen. Bitte warte kurz."
                    else -> "Serverfehler (HTTP $code)."
                }
            }
            return ApiException(code, parsed.error.ifBlank { "http_$code" }, msg)
        }
        return ApiException(
            code,
            "http_$code",
            when (code) {
                403 -> "Keine Berechtigung für diesen Bereich."
                404 -> "API-Endpunkt nicht gefunden (HTTP 404). Bitte prüfe, ob das Backend deployed ist."
                503 -> "Der Server ist vorübergehend nicht erreichbar (HTTP 503)."
                else -> "Verbindungsfehler (HTTP $code)."
            }
        )
    }
}
