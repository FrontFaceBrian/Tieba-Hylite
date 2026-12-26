/*
 * Phase 544: update check shared by the About page
 * (325-328 sheet, 333-335/339 download state) and the
 * launch-time auto check. The dead "CI update" switch
 * in More settings became "auto check for updates":
 * on launch, query GitHub releases/latest once per
 * process and pop this dialog only when a newer
 * release exists; latest/failed stay silent.
 * Phase 545: the popup is a Miuix GlassDialog instead
 * of the 325-328 GlassBottomSheet.
 * Phase 547: the changelog area animates its height
 * when the body arrives, instead of the panel jumping.
 * Phase 630: validate the downloaded APK (asset size
 * when known, archive parses, package matches) before
 * handing it to the installer; a corrupt/incomplete
 * download is deleted and the downloaded state cleared
 * instead of the installer reporting parse failure.
 */
package com.huanchengfly.tieba.post.ui.widgets.compose

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.utils.HttpClients
import com.huanchengfly.tieba.post.utils.appPreferences
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Phase 168: update check against this fork's GitHub releases. */
sealed interface UpdateResult {
    data class Available(
        val version: String,
        val url: String,
        val apkUrl: String?,
        val apkSize: Long,
        val body: String,
    ) : UpdateResult
    data class Latest(
        val version: String,
        val body: String,
    ) : UpdateResult
    data object None : UpdateResult
    data object Failed : UpdateResult
}

suspend fun fetchLatestRelease(): UpdateResult =
    withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("https://api.github.com/repos/FrontFaceBrian/Tieba-Hylite/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .build()
            HttpClients.shared.newCall(request).execute().use { response ->
                when {
                    response.code == 404 -> UpdateResult.None
                    !response.isSuccessful -> UpdateResult.Failed
                    else -> {
                        val json = JSONObject(response.body?.string().orEmpty())
                        val tag = json.optString("tag_name").removePrefix("v")
                        val url = json.optString("html_url")
                        // Phase 212: grab the APK asset
                        // too -- the update action downloads
                        // it directly instead of landing on
                        // the release page.
                        val assets = json.optJSONArray("assets")
                        var apkUrl: String? = null
                        var apkSize = -1L
                        if (assets != null) {
                            for (i in 0 until assets.length()) {
                                val asset = assets.optJSONObject(i) ?: continue
                                if (asset.optString("name").endsWith(".apk")) {
                                    apkUrl = asset.optString("browser_download_url")
                                        .takeIf { it.isNotEmpty() }
                                    apkSize = asset.optLong("size", -1L)
                                    break
                                }
                            }
                        }
                        val local = BuildConfig.VERSION_NAME.substringBefore('+')
                        // Phase 711: newer tag without an APK asset
                        // means the release is published but the
                        // package is not attached yet: stay silent
                        // instead of offering the release page HTML
                        // as the download.
                        if (tag.isNotEmpty() && apkUrl != null &&
                            isNewerVersion(tag, local)
                        ) {
                            UpdateResult.Available(
                                tag,
                                url,
                                apkUrl,
                                apkSize,
                                json.optString("body"),
                            )
                        } else {
                            UpdateResult.Latest(
                                tag.ifEmpty { local },
                                json.optString("body"),
                            )
                        }
                    }
                }
            }
        }.getOrElse { UpdateResult.Failed }
    }

private val autoCheckDone = AtomicBoolean(false)

/**
 * Phase 544: launch-time auto check. Composed once in
 * MainActivityV2's Content; runs at most once per
 * process, only when the More-settings switch is on,
 * and only surfaces the dialog for a newer release.
 * The dialog registers in the activity root scaffold
 * (renderInRootScaffold default) with no backdrop --
 * pages record their own, so at root there is nothing
 * safe to sample and the opaque fill is used.
 */
@Composable
fun AutoUpdateCheckOnLaunch() {
    val context = LocalContext.current
    var updateInfo by remember {
        mutableStateOf<UpdateResult.Available?>(null)
    }
    LaunchedEffect(Unit) {
        if (!context.appPreferences.autoCheckUpdate) return@LaunchedEffect
        if (!autoCheckDone.compareAndSet(false, true)) return@LaunchedEffect
        // Let the first screen settle before the sheet
        // can appear over it.
        delay(1200)
        val result = fetchLatestRelease()
        if (result is UpdateResult.Available) {
            updateInfo = result
        }
    }
    updateInfo?.let { info ->
        UpdateDialog(
            version = info.version,
            body = info.body,
            downloadUrl = info.apkUrl ?: info.url,
            apkSize = info.apkSize,
            checking = false,
            backdrop = null,
            onDismiss = { updateInfo = null },
        )
    }
}

/**
 * The update dialog (325-328 sheet until phase 545)
 * with the 327 in-app DownloadManager download and
 * the 333-335/339 persisted download/install state.
 * [downloadUrl] null means no update to download
 * (already latest or still checking). [backdrop]
 * samples the caller's page (About); null uses the
 * opaque fill (launch-time auto check). Always
 * hosted by the activity root scaffold (362/364
 * dialog contract: no self-hosted Scaffold).
 */
@Composable
fun UpdateDialog(
    version: String,
    body: String,
    downloadUrl: String?,
    apkSize: Long = -1L,
    checking: Boolean,
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
) {
    // Phase 545: internal visibility so the dialog's
    // exit animation plays before the caller drops
    // the state (same pattern as BaseDialog).
    var visible by remember { mutableStateOf(true) }
    val context = LocalContext.current
    // Phase 339: persisted in appPreferences (seeded
    // here, written through at every assignment below)
    // instead of rememberSaveable, which did not
    // survive navigating away and re-entering: a
    // finished APK was downloaded again, and leaving
    // mid-download then re-tapping could enqueue a
    // second DownloadManager request to the same file.
    // The finished APK stays installable without
    // downloading it again (e.g. after granting
    // unknown-sources permission in system settings
    // and coming back); "downloaded" is derived from
    // downloadedVersion being non-empty.
    var downloadId by remember {
        mutableStateOf(context.appPreferences.updateDownloadId)
    }
    var downloadProgress by remember { mutableIntStateOf(-1) }
    // Phase 335: which version the downloaded APK is.
    // The file survives installing it, so a bare
    // "downloaded" flag would offer the old APK again
    // when the next release appears; only offer
    // install when it matches the available version.
    // This also lets the flag survive re-checking for
    // updates (dismissing the sheet and checking again
    // used to clear it and re-download the same APK).
    var downloadedVersion by remember {
        mutableStateOf(
            context.appPreferences.updateDownloadedVersion ?: ""
        )
    }
    var downloadingVersion by remember {
        mutableStateOf(
            context.appPreferences.updateDownloadingVersion ?: ""
        )
    }
    LaunchedEffect(downloadId) {
        if (downloadId < 0) return@LaunchedEffect
        val dm = context.getSystemService(
            Context.DOWNLOAD_SERVICE
        ) as DownloadManager
        while (true) {
            val cursor = dm.query(
                DownloadManager.Query().setFilterById(downloadId)
            )
            var done = false
            if (cursor == null || !cursor.moveToFirst()) {
                // Download row gone (cleared from the
                // system Downloads UI): stop polling
                // instead of looping forever.
                cursor?.close()
                downloadId = -1L
                context.appPreferences.updateDownloadId = -1L
                downloadProgress = -1
                downloadingVersion = ""
                context.appPreferences.updateDownloadingVersion = ""
                context.toastShort(
                    R.string.toast_check_update_failed
                )
                break
            }
            cursor.use {
                val status = it.getInt(
                    it.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_STATUS
                    )
                )
                val soFar = it.getLong(
                    it.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR
                    )
                )
                val total = it.getLong(
                    it.getColumnIndexOrThrow(
                        DownloadManager.COLUMN_TOTAL_SIZE_BYTES
                    )
                )
                if (total > 0) {
                    downloadProgress =
                        (soFar * 100 / total).toInt()
                }
                if (status ==
                    DownloadManager.STATUS_SUCCESSFUL
                ) {
                    done = true
                    if (downloadingVersion.isNotEmpty()) {
                        downloadedVersion = downloadingVersion
                        context.appPreferences
                            .updateDownloadedVersion =
                            downloadingVersion
                        downloadingVersion = ""
                        context.appPreferences
                            .updateDownloadingVersion = ""
                    }
                    // Phase 339: the persisted id can be
                    // reconciled on a later visit,
                    // possibly after that version was
                    // already installed (e.g. via the
                    // download notification); only pop the
                    // installer for a version newer than
                    // the running one, and drop stale
                    // downloaded state otherwise. A missing
                    // file (installUpdateApk false) also
                    // clears it so the button offers a
                    // fresh download.
                    if (isNewerVersion(
                            downloadedVersion,
                            BuildConfig.VERSION_NAME
                                .substringBefore('+'),
                        )
                    ) {
                        if (!installUpdateApk(context, apkSize)) {
                            downloadedVersion = ""
                            context.appPreferences
                                .updateDownloadedVersion = ""
                            context.toastShort(
                                R.string.toast_update_apk_corrupt
                            )
                        }
                    } else {
                        downloadedVersion = ""
                        context.appPreferences
                            .updateDownloadedVersion = ""
                    }
                } else if (status ==
                    DownloadManager.STATUS_FAILED
                ) {
                    done = true
                    downloadingVersion = ""
                    context.appPreferences
                        .updateDownloadingVersion = ""
                    context.toastShort(
                        R.string.toast_check_update_failed
                    )
                }
            }
            if (done) {
                downloadId = -1L
                context.appPreferences.updateDownloadId = -1L
                downloadProgress = -1
                break
            }
            delay(500)
        }
    }
    GlassDialog(
        show = visible,
        // Phase 572: 关闭模糊 -- opaque panel, no sampling.
        backdrop = rememberBlurGatedBackdrop(backdrop),
        title = "v" + version,
        onDismissRequest = { visible = false },
        onDismissFinished = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Phase 547: checking opens with no body,
            // then the changelog arrives and the panel
            // height jumped in one frame. The changelog
            // area alone animates its height (490 settle
            // spring, damping 1 so the panel does not
            // overshoot), anchored top-start so the text
            // reveals downward and the action row below
            // is pushed down smoothly instead of being
            // clipped at its final offset. Opening with
            // a body already present does not animate
            // (animateContentSize skips the first size).
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 1f,
                            stiffness = 246.7f,
                            visibilityThreshold =
                                IntSize.VisibilityThreshold,
                        ),
                        alignment = Alignment.TopStart,
                    ),
            ) {
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme
                            .onSurfaceVariantSummary,
                        modifier = Modifier
                            .fillMaxWidth()
                            // Phase 545: the dialog panel has
                            // no height cap on phones; cap
                            // the changelog so a long body
                            // scrolls instead of pushing
                            // the actions off-panel.
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
            val canInstallDownloaded =
                downloadedVersion.isNotEmpty() &&
                    downloadUrl != null &&
                    downloadedVersion == version &&
                    updateApkFile(context)
                        .let { it.exists() && it.length() > 0 }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Normal,
                    onClick = { visible = false },
                ) {
                    Text(
                        text = "取消",
                        style = MiuixTheme.textStyles.button,
                    )
                }
                GlassDialogButton(
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                    onClick = {
                        if (canInstallDownloaded &&
                            downloadId < 0
                        ) {
                            if (!installUpdateApk(context, apkSize)) {
                                // Corrupt/incomplete file
                                // (deleted by the check) or
                                // vanished externally: reset
                                // so the button offers a
                                // fresh download.
                                downloadedVersion = ""
                                context.appPreferences
                                    .updateDownloadedVersion = ""
                                context.toastShort(
                                    R.string.toast_update_apk_corrupt
                                )
                            }
                        } else if (downloadUrl != null &&
                            downloadId < 0
                        ) {
                            downloadingVersion = version
                            context.appPreferences
                                .updateDownloadingVersion =
                                version
                            downloadedVersion = ""
                            context.appPreferences
                                .updateDownloadedVersion = ""
                            downloadId = startUpdateDownload(
                                context,
                                downloadUrl,
                            )
                            context.appPreferences
                                .updateDownloadId = downloadId
                            if (downloadId < 0) {
                                downloadingVersion = ""
                                context.appPreferences
                                    .updateDownloadingVersion =
                                    ""
                                openUpdateInBrowser(
                                    context,
                                    downloadUrl,
                                )
                            }
                        }
                    },
                    enabled = downloadUrl != null &&
                        downloadId < 0,
                ) {
                    Text(
                        text = when {
                            downloadId >= 0 &&
                                downloadProgress >= 0 ->
                                "下载中 $downloadProgress%"
                            downloadId >= 0 -> "下载中…"
                            checking -> "检查中…"
                            canInstallDownloaded -> "安装更新"
                            downloadUrl != null -> "下载更新"
                            else -> "暂无更新"
                        },
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}

private fun openUpdateInBrowser(context: Context, url: String) {
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse(url),
    )
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        context.toastShort(R.string.toast_check_update_failed)
    }
}

private fun updateApkFile(context: Context): File = File(
    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
    "TiebaHylite-update.apk",
)

private fun startUpdateDownload(
    context: Context,
    url: String,
): Long = runCatching {
    val file = updateApkFile(context)
    if (file.exists()) file.delete()
    val request = DownloadManager.Request(Uri.parse(url))
        .setTitle("贴吧Hylite 更新")
        .setNotificationVisibility(
            DownloadManager.Request.VISIBILITY_VISIBLE
        )
        .setDestinationInExternalFilesDir(
            context,
            Environment.DIRECTORY_DOWNLOADS,
            "TiebaHylite-update.apk",
        )
    val dm = context.getSystemService(
        Context.DOWNLOAD_SERVICE
    ) as DownloadManager
    dm.enqueue(request)
}.getOrDefault(-1L)

/**
 * Phase 630: a download can finish "successfully" yet
 * be truncated/corrupt (the installer then reports
 * parse failure). Only a file whose size matches the
 * release asset (when known), that PackageManager can
 * parse as an archive, and whose package matches this
 * app is installable.
 */
private fun isValidUpdateApk(
    context: Context,
    expectedSize: Long,
): Boolean {
    val file = updateApkFile(context)
    if (!file.exists() || file.length() == 0L) return false
    if (expectedSize > 0 && file.length() != expectedSize) {
        return false
    }
    return runCatching {
        context.packageManager
            .getPackageArchiveInfo(file.absolutePath, 0)
            ?.packageName == context.packageName
    }.getOrDefault(false)
}

/**
 * Returns false when there is no valid APK to install
 * (missing, or corrupt/incomplete -- deleted here so
 * the next tap downloads afresh); sending the user to
 * the unknown-sources settings still counts as handled
 * (the downloaded flag stays set so they can tap
 * install again on return).
 */
private fun installUpdateApk(
    context: Context,
    expectedSize: Long = -1L,
): Boolean {
    if (!isValidUpdateApk(context, expectedSize)) {
        updateApkFile(context).delete()
        return false
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        !context.packageManager.canRequestPackageInstalls()
    ) {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + context.packageName),
                )
            )
        }
        return true
    }
    val file = updateApkFile(context)
    val uri = FileProvider.getUriForFile(
        context,
        context.packageName + ".share.FileProvider",
        file,
    )
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(
                    uri,
                    "application/vnd.android.package-archive",
                )
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_ACTIVITY_NEW_TASK
                )
            }
        )
    }
    return true
}

fun isNewerVersion(remote: String, local: String): Boolean {
    // Segments may carry a letter suffix (1.1.5b is a revision after
    // 1.1.5): compare the numeric part first, then the suffix, where
    // no suffix sorts before any letter. Plain toIntOrNull would turn
    // "5b" into 0 and rank 1.1.5b below 1.1.5.
    fun parts(version: String): List<Pair<Int, String>> =
        version.split('.').map { segment ->
            val number = segment.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            val suffix = segment.dropWhile { it.isDigit() }
            number to suffix
        }
    val remoteParts = parts(remote)
    val localParts = parts(local)
    for (i in 0 until maxOf(remoteParts.size, localParts.size)) {
        val (rNumber, rSuffix) = remoteParts.getOrElse(i) { 0 to "" }
        val (lNumber, lSuffix) = localParts.getOrElse(i) { 0 to "" }
        if (rNumber != lNumber) return rNumber > lNumber
        if (rSuffix != lSuffix) return rSuffix > lSuffix
    }
    return false
}
