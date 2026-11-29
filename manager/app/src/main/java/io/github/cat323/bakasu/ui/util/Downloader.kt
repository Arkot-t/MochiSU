package io.github.cat323.bakasu.ui.util

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import io.github.cat323.bakasu.BuildConfig
import io.github.cat323.bakasu.ksuApp
import io.github.cat323.bakasu.ui.util.module.LatestVersionInfo

/**
 * @author weishu
 * @date 2023/6/22.
 */
@SuppressLint("Range")
fun download(
    context: Context,
    url: String,
    fileName: String,
    description: String,
    onDownloaded: (Uri) -> Unit = {},
    onDownloading: () -> Unit = {}
) {
    val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    val query = DownloadManager.Query()
    query.setFilterByStatus(DownloadManager.STATUS_RUNNING or DownloadManager.STATUS_PAUSED or DownloadManager.STATUS_PENDING)
    downloadManager.query(query).use { cursor ->
        while (cursor.moveToNext()) {
            val uri = cursor.getString(cursor.getColumnIndex(DownloadManager.COLUMN_URI))
            val localUri = cursor.getString(cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI))
            val status = cursor.getInt(cursor.getColumnIndex(DownloadManager.COLUMN_STATUS))
            val columnTitle = cursor.getString(cursor.getColumnIndex(DownloadManager.COLUMN_TITLE))
            if (url == uri || fileName == columnTitle) {
                if (status == DownloadManager.STATUS_RUNNING || status == DownloadManager.STATUS_PENDING) {
                    onDownloading()
                    return
                } else if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    onDownloaded(localUri.toUri())
                    return
                }
            }
        }
    }

    val request = DownloadManager.Request(url.toUri())
        .setDestinationInExternalPublicDir(
            Environment.DIRECTORY_DOWNLOADS,
            fileName
        )
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setMimeType("application/zip")
        .setTitle(fileName)
        .setDescription(description)

    downloadManager.enqueue(request)
}

// Release asset names: "MochiSU_v1.2.0_30123-release.apk" (any phone), "MochiSU_Hoshi_v1.2.0_30123-release.apk" (Samsung
// edition) and "MochiSU_Kitsune_v1.2.0_30123-release.apk" (SuSFS edition). Group 1 is the edition marker, group 3 the
// version code. Each app only takes the asset of its own edition.
private val APK_VERSION_REGEX = Regex("""^MochiSU_(Hoshi_|Kitsune_)?(.+)_(\d+)-[A-Za-z]+\.apk$""")

fun checkNewVersion(preferSpoofed: Boolean? = null): LatestVersionInfo {
    // Updates only come from the configured repository ("" = updater off): stock KernelSU-Next releases are
    // signed with another key and could never be installed over this app anyway.
    if (BuildConfig.UPDATE_REPO.isBlank()) return LatestVersionInfo()
    // Each app is released on its own (v0.2.1-mochi, v0.2.1-hoshi, v0.2.1-kitsune), so "releases/latest" would only
    // ever be one of them. Read the recent releases, newest first, and take the first one that carries this app's APK.
    val url = "https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases?per_page=15"
    val defaultValue = LatestVersionInfo()
    val wantedEdition = if (BuildConfig.EDITION == "mochi") "" else BuildConfig.EDITION
    runCatching {
        ksuApp.okhttpClient.newCall(okhttp3.Request.Builder().url(url).build()).execute()
            .use { response ->
                if (!response.isSuccessful) {
                    return defaultValue
                }
                val body = response.body?.string() ?: return defaultValue
                val releases = org.json.JSONArray(body)

                for (r in 0 until releases.length()) {
                    val json = releases.getJSONObject(r)
                    if (json.optBoolean("draft") || json.optBoolean("prerelease")) continue
                    val changelog = json.optString("body")
                    // "v0.2.1-hoshi" -> "v0.2.1": the edition suffix is only there to keep the three tags apart
                    val rawTag = json.optString("tag_name", "")
                    val versionTag = Regex("""^v?\d+(\.\d+)*""").find(rawTag)?.value?.let { if (it.startsWith("v")) it else "v$it" } ?: rawTag

                    val assets = json.optJSONArray("assets") ?: continue

                    // (versionCode, downloadUrl)
                    val mainApk = mutableListOf<Pair<Int, String>>()
                    val spoofedApk = mutableListOf<Pair<Int, String>>()

                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.getString("name")
                        val matchResult = APK_VERSION_REGEX.find(name) ?: continue
                        if (matchResult.groupValues[1].removeSuffix("_").lowercase() != wantedEdition) continue
                        val versionCode = matchResult.groupValues[3].toIntOrNull() ?: continue
                        val apkInfo = versionCode to asset.getString("browser_download_url")

                        if (name.contains("spoofed", ignoreCase = true)) {
                            spoofedApk.add(apkInfo)
                        } else {
                            mainApk.add(apkInfo)
                        }
                    }

                    val newestMain = mainApk.maxByOrNull { it.first }
                    val newestSpoofed = spoofedApk.maxByOrNull { it.first }
                    val selectedApk = if (preferSpoofed == true) {
                        newestSpoofed ?: newestMain
                    } else {
                        newestMain ?: newestSpoofed
                    }

                    if (selectedApk != null) {
                        return LatestVersionInfo(
                            versionCode = selectedApk.first,
                            downloadUrl = selectedApk.second,
                            changelog = changelog,
                            versionTag = versionTag,
                            hasSpoofed = newestSpoofed != null,
                        )
                    }
                }
            }
    }
    return defaultValue
}

// GitHub allows 60 unauthenticated API calls per hour. The home screen asked on
// every visit, so heavy navigation could silently exhaust the quota. Remember a
// successful answer for a while instead.
private const val UPDATE_CACHE_MS = 30 * 60 * 1000L
private val updateCache = java.util.concurrent.ConcurrentHashMap<Boolean, Pair<Long, LatestVersionInfo>>()

fun checkNewVersionCached(preferSpoofed: Boolean = false): LatestVersionInfo {
    val now = System.currentTimeMillis()
    updateCache[preferSpoofed]?.let { (time, info) ->
        if (now - time < UPDATE_CACHE_MS) return info
    }
    val info = checkNewVersion(preferSpoofed)
    if (info.versionCode > 0) updateCache[preferSpoofed] = now to info
    return info
}

@Composable
fun DownloadListener(context: Context, onDownloaded: (Uri) -> Unit) {
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            @SuppressLint("Range")
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == DownloadManager.ACTION_DOWNLOAD_COMPLETE) {
                    val id = intent.getLongExtra(
                        DownloadManager.EXTRA_DOWNLOAD_ID, -1
                    )
                    val query = DownloadManager.Query().setFilterById(id)
                    val downloadManager =
                        context?.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                    // The cursor was never closed before, leaking one per finished download
                    downloadManager.query(query).use { cursor ->
                        if (cursor.moveToFirst()) {
                            val status = cursor.getInt(
                                cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                            )
                            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                                val uri = cursor.getString(
                                    cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                                )
                                onDownloaded(uri.toUri())
                            }
                        }
                    }
                }
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
        onDispose {
            context.unregisterReceiver(receiver)
        }
    }
}
