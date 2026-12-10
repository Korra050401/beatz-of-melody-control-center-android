package de.beatzofmelody.controlcenter.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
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
import java.io.File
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
    val apkSizeBytes: Long
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val currentVersion: String) : UpdateUiState
    data class Available(val info: AppUpdateInfo) : UpdateUiState
    data class Downloading(val info: AppUpdateInfo, val progress: Float?) : UpdateUiState
    data class ReadyToInstall(val info: AppUpdateInfo, val apkFile: File, val needsPermission: Boolean) : UpdateUiState
    data class Error(val message: String, val info: AppUpdateInfo? = null) : UpdateUiState
}

object AppUpdater {
    private const val GITHUB_LATEST_URL =
        "https://api.github.com/repos/Korra050401/beatz-of-melody-control-center-android/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var dismissedVersion: String? = null
    private var initialCheckDone = false

    suspend fun checkForUpdates(silent: Boolean) {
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
                        apkSizeBytes = apkAsset.size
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

    suspend fun downloadAndInstall(context: Context, info: AppUpdateInfo) {
        _state.value = UpdateUiState.Downloading(info, progress = null)

        val downloadResult = withContext(Dispatchers.IO) {
            runCatching {
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                updatesDir.listFiles()?.forEach { oldFile ->
                    if (oldFile.isFile && oldFile.name.endsWith(".apk", ignoreCase = true)) {
                        oldFile.delete()
                    }
                }
                val safeName = info.apkName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val targetFile = File(updatesDir, safeName)

                val req = Request.Builder()
                    .url(info.apkUrl)
                    .header("User-Agent", "BeatzOfMelody-ControlCenter/${BuildConfig.VERSION_NAME}")
                    .get()
                    .build()

                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Download fehlgeschlagen (HTTP ${resp.code})")
                    }
                    val respBody = resp.body ?: throw IllegalStateException("Leere Download-Antwort")
                    val totalBytes = respBody.contentLength().takeIf { it > 0 } ?: info.apkSizeBytes

                    respBody.byteStream().use { input ->
                        targetFile.outputStream().use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var downloaded = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (totalBytes > 0L) {
                                    _state.value = UpdateUiState.Downloading(
                                        info = info,
                                        progress = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                    )
                                }
                            }
                            output.flush()
                        }
                    }
                }
                targetFile
            }
        }

        downloadResult.onSuccess { file ->
            launchInstaller(context, info, file)
        }.onFailure { err ->
            _state.value = UpdateUiState.Error(
                message = err.message ?: "Download fehlgeschlagen.",
                info = info
            )
        }
    }

    fun launchInstaller(context: Context, info: AppUpdateInfo, apkFile: File) {
        if (!apkFile.exists()) {
            _state.value = UpdateUiState.Error("Heruntergeladene APK-Datei nicht gefunden.", info)
            return
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            _state.value = UpdateUiState.ReadyToInstall(info, apkFile, needsPermission = true)
            return
        }

        _state.value = UpdateUiState.ReadyToInstall(info, apkFile, needsPermission = false)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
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
