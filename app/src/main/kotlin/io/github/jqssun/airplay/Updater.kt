package io.github.jqssun.airplay

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.core.content.IntentCompat
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Looks for a newer build in this repo's GitHub releases and downloads it. Installing needs one press of OK on
 * older Fire OS versions. Android only accepts an update signed with the same key as the installed app.
 */
object Updater {
    private const val TAG = "Updater"
    private const val LATEST = "https://api.github.com/repos/NickCanCode/tv/releases/latest"
    private const val TAG_PREFIX = "build-"
    private const val CHECK_EVERY_MS = 6 * 60 * 60 * 1000L

    private val _ready = MutableStateFlow<File?>(null)

    /** The downloaded update, once there is one to install. */
    val ready = _ready.asStateFlow()

    /** Checks now and then every few hours, until cancelled. */
    suspend fun run(context: Context) {
        while (true) {
            runCatching { withContext(Dispatchers.IO) { check(context.applicationContext) } }
                .onFailure { Log.w(TAG, "Update check failed: $it") }
            delay(CHECK_EVERY_MS)
        }
    }

    private fun check(context: Context) {
        val installed = PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
        val release = JSONObject(open(LATEST, "application/vnd.github+json").inputStream.bufferedReader().use { it.readText() })
        val latest = release.getString("tag_name").removePrefix(TAG_PREFIX).toLongOrNull() ?: return
        if (latest <= installed) return
        val assets = release.getJSONArray("assets")
        val asset = (0 until assets.length()).map(assets::getJSONObject).firstOrNull { it.getString("name") == "tv.apk" } ?: return
        val size = asset.getLong("size")

        val file = File(context.cacheDir, "update-$latest.apk")
        if (file.length() != size) {
            context.cacheDir.listFiles { f -> f.name.startsWith("update-") }?.forEach { it.delete() }
            val part = File(context.cacheDir, "update-$latest.part")
            open(asset.getString("url"), "application/octet-stream").inputStream.use { input ->
                part.outputStream().use { input.copyTo(it) }
            }
            check(part.length() == size) { "incomplete download" }
            check(part.renameTo(file)) { "could not save the download" }
        }
        _ready.value = file
    }

    private fun open(url: String, accept: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        setRequestProperty("Accept", accept)
        setRequestProperty("User-Agent", "tv-updater")
    }

    suspend fun install(context: Context, file: File) {
        runCatching { withContext(Dispatchers.IO) { commit(context.applicationContext, file) } }
            .onFailure { Log.w(TAG, "Could not start the update", it) }
    }

    private fun commit(context: Context, file: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("tv.apk", 0, file.length()).use { out ->
                file.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val result = PendingIntent.getBroadcast(
                context, id, Intent(context, UpdateReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or mutable
            )
            session.commit(result.intentSender)
        }
    }
}

/** Shows Android's own "install this update?" screen when it is needed. */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION ->
                IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                    ?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> Log.w("Updater", "Update failed ($status): ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
        }
    }
}
