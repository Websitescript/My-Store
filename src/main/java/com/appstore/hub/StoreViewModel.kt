package com.appstore.hub

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class AppItem(val app: StoreApp, val icon: Bitmap?, val desc: String)

enum class Status { Install, Update, Open }

class StoreViewModel(application: Application) : AndroidViewModel(application) {
    private val ctx = application
    private val pm = application.packageManager
    private val prefs = application.getSharedPreferences("store", Context.MODE_PRIVATE)
    private val iconCache = ConcurrentHashMap<String, Bitmap>()

    var items by mutableStateOf<List<AppItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
    var tick by mutableIntStateOf(0)
    val progress = mutableStateMapOf<String, Float>()

    var folderLink by mutableStateOf(prefs.getString("folder", null) ?: Config.FOLDER_LINK)
        private set
    var apiKey by mutableStateOf(prefs.getString("key", null) ?: Config.API_KEY)
        private set

    val configured: Boolean
        get() = Drive.folderId(folderLink) != null && apiKey.isNotBlank() && !apiKey.startsWith("PASTE")

    init {
        refresh()
    }

    fun saveConfig(link: String, key: String) {
        prefs.edit().putString("folder", link).putString("key", key).apply()
        folderLink = link
        apiKey = key
        refresh()
    }

    fun refresh() {
        val folder = Drive.folderId(folderLink)
        if (!configured || folder == null) {
            error = "Open Settings and add your Drive folder link and API key."
            return
        }
        if (loading) return
        viewModelScope.launch {
            loading = true
            error = null
            iconCache.clear()
            try {
                items = withContext(Dispatchers.IO) {
                    val list = Drive.list(folder, apiKey)
                    coroutineScope { list.map { a -> async { load(a) } }.awaitAll() }
                }
            } catch (e: Exception) {
                error = e.message ?: "Could not load the folder"
            }
            loading = false
        }
    }

    private fun load(a: StoreApp): AppItem {
        val icon = a.iconId?.let { id ->
            iconCache[id] ?: runCatching { Drive.bitmap(id, apiKey) }.getOrNull()?.also { iconCache[id] = it }
        }
        val desc = a.descId?.let { runCatching { Drive.text(it, apiKey) }.getOrNull() }.orEmpty().trim()
        return AppItem(a, icon, desc)
    }

    fun status(a: StoreApp): Status {
        tick // re-evaluate after returning from the installer
        val pkg = prefs.getString("pkg_${a.key}", null) ?: return Status.Install
        try {
            pm.getPackageInfo(pkg, 0)
        } catch (e: Exception) {
            return Status.Install
        }
        val storedVer = prefs.getString("ver_${a.key}", "") ?: ""
        val storedMod = prefs.getString("mod_${a.key}", "") ?: ""
        val newer = if (a.version.isNotEmpty() && storedVer.isNotEmpty()) {
            Versions.compare(a.version, storedVer) > 0
        } else {
            a.apk.modified != storedMod
        }
        return if (newer) Status.Update else Status.Open
    }

    fun act(a: StoreApp) {
        if (status(a) == Status.Open) open(a) else install(a)
    }

    private fun open(a: StoreApp) {
        val pkg = prefs.getString("pkg_${a.key}", null) ?: return
        pm.getLaunchIntentForPackage(pkg)?.let {
            ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Installs the newest version, or a specific older one when [v] is given. */
    fun install(a: StoreApp, v: AppVersion? = null) {
        if (progress.containsKey(a.key)) return
        if (!pm.canRequestPackageInstalls()) {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            error = "Allow installs for this store, then tap the button again."
            return
        }
        val target = v?.file ?: a.apk
        val ver = v?.version ?: a.version
        viewModelScope.launch {
            error = null
            progress[a.key] = 0f
            try {
                val file = withContext(Dispatchers.IO) {
                    val dir = File(ctx.cacheDir, "apks").apply { mkdirs() }
                    val f = File(dir, a.key.replace(' ', '_') + ".apk")
                    Drive.download(target.id, apiKey, f, target.size) { p -> progress[a.key] = p }
                    f
                }
                val info = pm.getPackageArchiveInfo(file.path, 0)
                prefs.edit()
                    .putString("pkg_${a.key}", info?.packageName)
                    .putString("ver_${a.key}", ver)
                    .putString("mod_${a.key}", target.modified)
                    .apply()
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: Exception) {
                error = "Download failed: ${e.message}"
            }
            progress.remove(a.key)
        }
    }
}
