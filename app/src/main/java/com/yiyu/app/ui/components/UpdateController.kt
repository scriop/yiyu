package com.yiyu.app.ui.components

import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.yiyu.app.BuildConfig
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.update.AppUpdateRepository
import com.yiyu.app.data.update.RemoteRelease
import com.yiyu.app.data.update.UpdateCheckResult
import com.yiyu.app.data.update.apkAsset
import com.yiyu.app.data.update.classifyUpdate
import com.yiyu.app.data.update.sha256HexOf
import com.yiyu.app.data.update.shouldShowAutoUpdate
import com.yiyu.app.data.update.versionLabelOfTag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class UpdateDownloadStatus { DOWNLOADING, COMPLETED, FAILED }

data class UpdateDownloadState(
    val release: RemoteRelease,
    val id: Long,
    val progress: Int = 0,
    val status: UpdateDownloadStatus = UpdateDownloadStatus.DOWNLOADING,
    val dialogVisible: Boolean = true,
    val errorMessage: String? = null,
)

private enum class InstallLaunchResult { LAUNCHED, NEED_PERMISSION, FAILED }
private data class DownloadCursorSnapshot(val found: Boolean, val status: Int, val progress: Int)

class UpdateController(
    private val context: Context,
    private val settingsStore: SettingsStore,
    private val scope: CoroutineScope,
    private val repo: AppUpdateRepository = AppUpdateRepository(),
) {
    private val dm: DownloadManager get() = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    var checking by mutableStateOf(false)
        private set
    var available by mutableStateOf<RemoteRelease?>(null)
        private set
    var download by mutableStateOf<UpdateDownloadState?>(null)
        private set
    var notice by mutableStateOf<String?>(null)
        private set

    private var autoStarted = false
    private var autoRunning = false
    private var pollJob: Job? = null
    private var autoInstalledId: Long = -1L
    private var hostActivity: Activity? = null

    fun attachActivity(activity: Activity?) {
        hostActivity = activity
    }

    fun consumeNotice() {
        notice = null
    }


    fun manualCheck() {
        if (checking) return
        scope.launch {
            val startedAt = System.currentTimeMillis()
            checking = true
            available = null
            notice = null
            var result: UpdateCheckResult? = null
            var errorText: String? = null
            try {
                result = classifyUpdate(repo.fetchLatestRelease(), BuildConfig.VERSION_NAME)
            } catch (ce: CancellationException) {
                checking = false
                throw ce
            } catch (t: Throwable) {
                errorText = t.message?.takeIf { it.isNotBlank() } ?: "检查更新失败，请稍后重试"
            }
            val remain = CHECK_SPIN_MIN_MS - (System.currentTimeMillis() - startedAt)
            if (remain > 0) delay(remain)
            checking = false
            if (errorText != null) {
                notice = errorText
                return@launch
            }
            when (val r = result) {
                UpdateCheckResult.Latest, null -> notice = "当前已是最新版本 v${BuildConfig.VERSION_NAME}"
                is UpdateCheckResult.MissingApk -> notice = "新版本 ${r.release.tag} 暂未提供 APK"
                is UpdateCheckResult.Available -> available = r.release
            }
        }
    }

    fun autoCheckColdStart() {
        if (autoStarted || autoRunning) return
        autoStarted = true
        scope.launch {
            if (autoRunning) return@launch
            autoRunning = true
            try {
                val release = repo.fetchLatestRelease()
                when (val r = classifyUpdate(release, BuildConfig.VERSION_NAME)) {
                    is UpdateCheckResult.Available -> {
                        val ignored = settingsStore.settings.value.ignoredUpdateVersionName
                        if (available == null && shouldShowAutoUpdate(r.release.tag, ignored)) {
                            available = r.release
                        }
                    }
                    else -> Unit
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            } finally {
                autoRunning = false
            }
        }
    }

    fun onIgnoreVersion() {
        val rel = available ?: return
        settingsStore.ignoreUpdateVersionName(versionLabelOfTag(rel.tag))
        available = null
    }

    fun dismissAvailable() {
        available = null
        download = download?.copy(dialogVisible = false)
    }

    fun startDownload() {
        val release = available ?: download?.release ?: return
        val asset = release.apkAsset() ?: run {
            available = null
            download = null
            notice = "新版本 ${release.tag} 暂未提供 APK"
            return
        }
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: run {
            available = null
            download = null
            notice = "无法访问存储目录，无法开始下载"
            return
        }
        pollJob?.cancel()
        download?.let { runCatching { dm.remove(it.id) } }
        val oldFile = File(dir, asset.name)
        if (oldFile.exists()) runCatching { oldFile.delete() }

        val request = DownloadManager.Request(Uri.parse(asset.browserDownloadUrl))
            .setTitle("一域 ${release.tag}")
            .setDescription(asset.name)
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, asset.name)

        val id = try {
            dm.enqueue(request)
        } catch (e: Exception) {
            available = null
            download = null
            notice = "启动下载失败，请检查网络后重试"
            return
        }
        available = null
        autoInstalledId = -1L
        download = UpdateDownloadState(
            release = release,
            id = id,
            progress = 0,
            status = UpdateDownloadStatus.DOWNLOADING,
            dialogVisible = true,
            errorMessage = null,
        )
        notice = "已开始下载 ${asset.name}"
        pollJob = scope.launch { pollDownload(id, release) }
    }

    fun cancelDownload() {
        val cur = download
        download = null
        pollJob?.cancel()
        pollJob = null
        if (cur != null) {
            runCatching { dm.remove(cur.id) }
            cur.release.apkAsset()?.let { asset ->
                runCatching {
                    File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), asset.name).delete()
                }
            }
        }
    }

    fun installDownloadFromButton() {
        val cur = download ?: return
        if (cur.status != UpdateDownloadStatus.COMPLETED) return
        performInstall(cur.id, cur.release)
    }

    private suspend fun pollDownload(id: Long, release: RemoteRelease) {
        while (scope.isActive) {
            val snap = withContext(Dispatchers.IO) { readCursor(id) }
            val cur = download
            if (cur == null || cur.id != id) return
            if (!snap.found) {
                delay(500)
                continue
            }
            if (cur.status == UpdateDownloadStatus.DOWNLOADING && cur.progress != snap.progress) {
                download = cur.copy(progress = snap.progress)
            }
            when (snap.status) {
                DownloadManager.STATUS_SUCCESSFUL -> {
                    val expected = release.sha256
                    val ok = expected.isNullOrBlank() || verifySha256(id, expected)
                    val latest = download ?: return
                    if (latest.id != id) return
                    if (ok) {
                        download = latest.copy(progress = 100, status = UpdateDownloadStatus.COMPLETED, errorMessage = null)
                        if (autoInstalledId != id) {
                            autoInstalledId = id
                            performInstall(id, release)
                        }
                    } else {
                        withContext(Dispatchers.IO) { runCatching { dm.remove(id) } }
                        download = latest.copy(status = UpdateDownloadStatus.FAILED, errorMessage = "安装包校验失败，已清理异常文件，请重试")
                        if (!latest.dialogVisible) notice = "安装包校验失败，已清理异常文件，请重试"
                    }
                    return
                }
                DownloadManager.STATUS_FAILED -> {
                    download = cur.copy(status = UpdateDownloadStatus.FAILED, errorMessage = "下载失败，请检查网络后重试")
                    if (!cur.dialogVisible) notice = "下载失败，请检查网络后重试"
                    return
                }
            }
            delay(500)
        }
    }

    private fun readCursor(id: Long): DownloadCursorSnapshot {
        var result = DownloadCursorSnapshot(found = false, status = -1, progress = 0)
        runCatching {
            dm.query(DownloadManager.Query().setFilterById(id))?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val downloaded = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                    val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val pct = if (total > 0) ((downloaded * 100) / total).toInt().coerceIn(0, 100) else 0
                    result = DownloadCursorSnapshot(found = true, status = status, progress = pct)
                }
            }
        }
        return result
    }

    private suspend fun verifySha256(id: Long, expectedHex: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uri = dm.getUriForDownloadedFile(id) ?: return@runCatching false
            val input = context.contentResolver.openInputStream(uri) ?: return@runCatching false
            sha256HexOf(input).equals(expectedHex, ignoreCase = true)
        }.getOrDefault(false)
    }

    private fun performInstall(id: Long, release: RemoteRelease) {
        val asset = release.apkAsset() ?: return
        val localFile = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), asset.name)
        var uri: Uri? = null
        if (localFile.exists() && localFile.isFile) {
            uri = runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", localFile)
            }.getOrNull()
        }
        if (uri == null) uri = runCatching { dm.getUriForDownloadedFile(id) }.getOrNull()

        val activity = hostActivity
        val starterContext: Context = activity ?: context.applicationContext
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            notice = "请先允许安装未知来源应用，完成后返回点击「立即安装」"
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                if (activity == null) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                starterContext.startActivity(intent)
            }
            return
        }
        if (uri == null) {
            notice = "安装包文件不存在，请重新下载"
            return
        }
        val ok = runCatching {
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (activity == null) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            starterContext.startActivity(intent)
            true
        }.getOrDefault(false)
        notice = if (ok) "下载完成，开始安装" else "无法打开安装程序，请点击「立即安装」重试"
    }

    companion object {
        private const val CHECK_SPIN_MIN_MS = 700L
    }
}
