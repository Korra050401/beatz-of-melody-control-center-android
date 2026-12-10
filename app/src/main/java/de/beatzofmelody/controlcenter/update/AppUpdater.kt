package de.beatzofmelody.controlcenter.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import de.beatzofmelody.controlcenter.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
data class GithubReleaseResponse(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GithubReleaseAsset> = emptyList()
)

@Serializable
data class GithubReleaseAsset(
    val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = "",
    val size: Long = 0L
)

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val releaseNotes: String,
    val apkName: String,
    val apkUrl: String,
    val releaseUrl: String
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class Available(val info: AppUpdateInfo) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

object AppUpdater {
    private const val GITHUB_LATEST_URL =
        "https://api.github.com/repos/Korra050401/beatz-of-melody-control-center-android/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var dismissedVersion: String? = null
    private var initialCheckDone = false

    suspend fun checkForUpdates(silent: Boolean) {
        if (!BuildConfig.ENABLE_SELF_UPDATER) return
        if (silent && initialCheckDone) return
        initialCheckDone = true
        if (!silent) {
            _state.value = UpdateUiState.Checking
        }

        val result = withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url(GITHUB_LATEST_URL)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "BeatzOfMelody-ControlCenter/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("GitHub-Antwort ${resp.code}")
                    }
                    val body = resp.body?.string().orEmpty()
                    json.decodeFromString(GithubReleaseResponse.serializer(), body)
                }
            }
        }

        result.onSuccess { release ->
            val latest = normalizeVersion(release.tagName.ifBlank { release.name })
            val current = normalizeVersion(BuildConfig.VERSION_NAME)
            val apkAsset = release.assets.firstOrNull { asset ->
                asset.name.endsWith(".apk", ignoreCase = true) &&
                    !asset.name.contains("unsigned", ignoreCase = true) &&
                    asset.downloadUrl.startsWith("https://")
            }

            if (latest.isNotBlank() && apkAsset != null && isVersionNewer(latest, current)) {
                if (silent && dismissedVersion == latest) {
                    return
                }
                _state.value = UpdateUiState.Available(
                    AppUpdateInfo(
                        latestVersion = latest,
                        currentVersion = current,
                        releaseNotes = release.body.trim(),
                        apkName = apkAsset.name,
                        apkUrl = apkAsset.downloadUrl,
                        releaseUrl = release.htmlUrl.ifBlank { apkAsset.downloadUrl }
                    )
                )
            } else if (!silent) {
                _state.value = UpdateUiState.UpToDate(current)
            }
        }.onFailure { err ->
            if (!silent) {
                _state.value = UpdateUiState.Error(
                    message = "Update-Prüfung fehlgeschlagen: ${err.message ?: "Unbekannter Fehler"}"
                )
            }
        }
    }

    fun openDownloadInBrowser(context: Context, info: AppUpdateInfo) {
        val targetUrl = info.apkUrl.ifBlank { info.releaseUrl }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
            _state.value = UpdateUiState.Idle
        }.onFailure {
            _state.value = UpdateUiState.Error("Download-Link konnte nicht im Browser geöffnet werden.")
        }
    }

    fun dismiss(version: String? = null) {
        if (!version.isNullOrBlank()) {
            dismissedVersion = version
        }
        _state.value = UpdateUiState.Idle
    }

    private fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')

    private fun isVersionNewer(candidate: String, current: String): Boolean {
        val cParts = candidate.split('.').map { it.toIntOrNull() ?: 0 }
        val curParts = current.split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(cParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val a = cParts.getOrElse(i) { 0 }
            val b = curParts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }
}
