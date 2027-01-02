/* SPDX-License-Identifier: Apache-2.0 — original shared application updater. */
package es.koalasan.suite.update

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.riyadm.wakenudge.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/** Public GitHub Releases only. No account, telemetry or access to personal content. */
object SuiteUpdates {
    internal const val APK_LIMIT = 256L * 1024L * 1024L
    private val busy = AtomicBoolean(false)
    private val cancelled = AtomicBoolean(false)
    private val safeTag = Regex("v[0-9]+\\.[0-9]+\\.[0-9]+")
    private val safeAsset = Regex("[A-Za-z0-9._-]+\\.apk")
    private val hex = Regex("[0-9a-f]{64}")
    private val hosts = setOf("api.github.com", "github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")

    private data class Update(val version: Long, val name: String, val url: URL, val sha: String, val size: Long)
    private data class Verified(val update: Update, val file: File)
    @Volatile private var verified: Verified? = null

    enum class Failure { CONNECTION, INVALID, SPACE, CHANGED, ALARM, INSTALLER }
    sealed interface Transfer {
        data object Idle : Transfer
        data object Resolving : Transfer
        data class Downloading(val version: String, val bytes: Long, val total: Long) : Transfer
        data class Verifying(val version: String) : Transfer
        data class PreparingInstall(val version: String) : Transfer
        data class Ready(val version: String) : Transfer
        data class Failed(val failure: Failure) : Transfer
        data object Cancelled : Transfer
    }
    private val _transfer = MutableStateFlow<Transfer>(Transfer.Idle)
    val transfer: StateFlow<Transfer> = _transfer.asStateFlow()

    /** Called only after the user taps Download on a release with its notes visible. */
    fun startDownload(context: Context, repo: String, expectedName: String, canInstall: () -> Boolean) {
        require(repo == "KoalaSan/Auriora")
        if (!canInstall()) { _transfer.value = Transfer.Failed(Failure.ALARM); return }
        if (!busy.compareAndSet(false, true)) return
        val app = context.applicationContext
        cancelled.set(false)
        verified = null
        _transfer.value = Transfer.Resolving
        Thread({
            var apk: File? = null
            var pending: File? = null
            try {
                checkCancelled()
                val update = resolve(repo, app.packageName, version(installed(app)))
                    ?: throw TransferFailure(Failure.CHANGED)
                if (update.name != expectedName) throw TransferFailure(Failure.CHANGED)
                checkCancelled()
                val directory = File(app.cacheDir, "suite-updates")
                if (!directory.exists() && !directory.mkdirs()) throw TransferFailure(Failure.SPACE)
                val candidate = File(directory, "update-${update.version}.apk")
                val partial = File(directory, "update-${update.version}.part")
                apk = candidate
                pending = partial
                partial.delete()
                if (!candidate.isFile || candidate.length() != update.size || sha(candidate) != update.sha) {
                    candidate.delete()
                    if (directory.usableSpace < update.size + 10L * 1024 * 1024) throw TransferFailure(Failure.SPACE)
                    val c = open(update.url)
                    try {
                        if (c.responseCode != 200) throw TransferFailure(Failure.CONNECTION)
                        val declared = c.contentLengthLong
                        if (declared >= 0 && declared != update.size) throw TransferFailure(Failure.INVALID)
                        _transfer.value = Transfer.Downloading(update.name, 0, update.size)
                        val digest = c.inputStream.use { input -> partial.outputStream().use { out ->
                            copyPayload(input, out, update.size, { cancelled.get() }) { done ->
                                _transfer.value = Transfer.Downloading(update.name, done, update.size)
                            }
                        } }
                        if (digest != update.sha) throw TransferFailure(Failure.INVALID)
                    } finally { c.disconnect() }
                    checkCancelled()
                    if (!partial.renameTo(candidate)) throw TransferFailure(Failure.SPACE)
                }
                checkCancelled()
                _transfer.value = Transfer.Verifying(update.name)
                verify(app, candidate, update)
                checkCancelled()
                verified = Verified(update, candidate)
                _transfer.value = Transfer.Ready(update.name)
            } catch (_: TransferCancelled) {
                pending?.delete()
                apk?.delete()
                _transfer.value = Transfer.Cancelled
            } catch (e: TransferFailure) {
                pending?.delete()
                apk?.delete()
                _transfer.value = Transfer.Failed(e.failure)
            } catch (_: IOException) {
                pending?.delete()
                apk?.delete()
                _transfer.value = if (cancelled.get()) Transfer.Cancelled else Transfer.Failed(Failure.CONNECTION)
            } catch (_: Exception) {
                pending?.delete()
                apk?.delete()
                _transfer.value = Transfer.Failed(Failure.INVALID)
            } finally { busy.set(false) }
        }, "auriora-update-download").start()
    }

    /** A new manual check clears a previous failure/cancellation, not an active transfer. */
    fun resetTransientState() {
        if (!busy.get() && (_transfer.value is Transfer.Failed || _transfer.value == Transfer.Cancelled)) {
            _transfer.value = Transfer.Idle
        }
    }

    /** Cancellation is cooperative; timeouts still bound an in-flight network read. */
    fun cancelDownload() {
        if (_transfer.value is Transfer.Downloading || _transfer.value == Transfer.Resolving ||
            _transfer.value is Transfer.Verifying) cancelled.set(true)
    }

    /** Explicit second tap. Revalidate the exact on-disk APK before granting installer access. */
    fun installVerified(activity: Activity, canInstall: () -> Boolean) {
        val candidate = verified ?: return
        if (!canInstall()) return
        if (!busy.compareAndSet(false, true)) return
        _transfer.value = Transfer.PreparingInstall(candidate.update.name)
        Thread({
            try {
                verify(activity.applicationContext, candidate.file, candidate.update)
                _transfer.value = Transfer.Ready(candidate.update.name)
                ui(activity) { if (canInstall()) install(activity, candidate.file) }
            } catch (_: Exception) {
                candidate.file.delete()
                verified = null
                _transfer.value = Transfer.Failed(Failure.INVALID)
            } finally { busy.set(false) }
        }, "auriora-update-install-check").start()
    }

    internal fun validUrl(url: URL): Boolean = url.protocol == "https" && url.userInfo == null &&
        (url.port == -1 || url.port == 443) && url.host.lowercase(Locale.ROOT) in hosts && url.ref == null

    private fun open(url: URL): HttpURLConnection {
        var next = url
        repeat(6) {
            require(validUrl(next))
            val c = next.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.useCaches = false
            c.connectTimeout = 12_000
            c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "KoalaSan-Android-Updater")
            c.setRequestProperty("Accept-Encoding", "identity")
            val status = c.responseCode
            if (status in setOf(301, 302, 303, 307, 308)) {
                val location = c.getHeaderField("Location")
                c.disconnect()
                next = URL(next, location ?: error("Missing redirect"))
            } else return c
        }
        error("Too many redirects")
    }

    private fun readJson(url: URL, max: Int, missingAllowed: Boolean = false): JSONObject? {
        val c = open(url)
        try {
            if (missingAllowed && c.responseCode == 404) return null
            if (c.responseCode != 200) throw TransferFailure(Failure.CONNECTION)
            val bytes = c.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var n: Int
                while (input.read(buffer).also { n = it } != -1) {
                    checkCancelled()
                    require(out.size() + n <= max)
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            }
            return JSONObject(String(bytes, Charsets.UTF_8))
        } finally { c.disconnect() }
    }

    private fun resolve(repo: String, pkg: String, installedVersion: Long): Update? {
        val release = readJson(URL("https://api.github.com/repos/$repo/releases/latest"), 1024 * 1024, true) ?: return null
        if (release.optBoolean("draft") || release.optBoolean("prerelease")) return null
        val tag = release.getString("tag_name")
        require(safeTag.matches(tag))
        val assets = release.getJSONArray("assets")
        val all = (0 until assets.length()).map { assets.getJSONObject(it) }
        val manifest = all.singleOrNull { it.optString("name") == "update.json" && it.optString("state") == "uploaded" } ?: return null
        val base = "https://github.com/$repo/releases/download/$tag/"
        require(manifest.getString("browser_download_url") == base + "update.json")
        val metadata = readJson(URL(base + "update.json"), 64 * 1024) ?: return null
        if (metadata.getString("packageName") != pkg) return null
        val newVersion = metadata.getLong("versionCode")
        if (newVersion <= installedVersion) return null
        val versionName = metadata.getString("versionName")
        require(versionName == tag.removePrefix("v"))
        val apk = metadata.getString("apkName")
        require(safeAsset.matches(apk))
        val digest = metadata.getString("sha256").lowercase(Locale.ROOT)
        require(hex.matches(digest))
        val asset = all.single { it.getString("name") == apk && it.optString("state") == "uploaded" }
        require(asset.getString("browser_download_url") == base + apk)
        val apiDigest = asset.optString("digest")
        if (apiDigest.isNotBlank() && apiDigest != "null") require(apiDigest == "sha256:$digest")
        val size = asset.getLong("size")
        require(size in 1..APK_LIMIT)
        return Update(newVersion, versionName, URL(base + apk), digest, size)
    }

    internal class TransferCancelled : IOException()
    private class TransferFailure(val failure: Failure) : IOException()
    private fun checkCancelled() { if (cancelled.get()) throw TransferCancelled() }

    /** Streams actual bytes, rejecting overflow/truncation before an APK is staged. JVM-testable seam. */
    internal fun copyPayload(input: InputStream, output: OutputStream, expected: Long,
                             cancelled: () -> Boolean, progress: (Long) -> Unit): String {
        require(expected in 1..APK_LIMIT)
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        var copied = 0L
        while (true) {
            if (cancelled()) throw TransferCancelled()
            val n = input.read(buffer)
            if (n < 0) break
            copied += n
            if (copied > expected) throw TransferFailure(Failure.INVALID)
            output.write(buffer, 0, n)
            digest.update(buffer, 0, n)
            progress(copied)
        }
        if (copied != expected) throw TransferFailure(Failure.INVALID)
        return hexString(digest.digest())
    }

    @Suppress("DEPRECATION") private fun installed(context: Context): PackageInfo =
        context.packageManager.getPackageInfo(context.packageName, signingFlag())
    @Suppress("DEPRECATION") private fun signingFlag(): Int = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    @Suppress("DEPRECATION") private fun version(p: PackageInfo): Long = if (Build.VERSION.SDK_INT >= 28) p.longVersionCode else p.versionCode.toLong()
    @Suppress("DEPRECATION") private fun signerSet(info: PackageInfo): Set<String> =
        (if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures)
            ?.map { hexString(MessageDigest.getInstance("SHA-256").digest(it.toByteArray())) }?.toSet().orEmpty()

    @Suppress("DEPRECATION") private fun verify(context: Context, apk: File, update: Update) {
        require(apk.canonicalFile.parentFile == File(context.cacheDir, "suite-updates").canonicalFile)
        require(apk.isFile && apk.length() == update.size && sha(apk) == update.sha)
        val current = installed(context)
        val archive = context.packageManager.getPackageArchiveInfo(apk.absolutePath, signingFlag()) ?: error("Invalid APK")
        require(archive.packageName == context.packageName && version(archive) == update.version &&
            archive.versionName == update.name && update.version > version(current))
        val signers = signerSet(current)
        require(signers.isNotEmpty() && signerSet(archive) == signers)
    }
    private fun sha(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val buffer = ByteArray(64 * 1024)
            var n: Int
            while (stream.read(buffer).also { n = it } != -1) md.update(buffer, 0, n)
        }
        return hexString(md.digest())
    }
    private fun hexString(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun install(a: Activity, apk: File) {
        try {
            if (!a.packageManager.canRequestPackageInstalls()) {
                AlertDialog.Builder(a).setTitle(R.string.update_allow_install_title)
                    .setMessage(R.string.update_allow_install_body)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.update_open_settings) { _, _ ->
                        runCatching { a.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${a.packageName}"))) }
                            .onFailure { _transfer.value = Transfer.Failed(Failure.INSTALLER) }
                    }.show()
                return
            }
            val uri = FileProvider.getUriForFile(a, "${a.packageName}.suiteupdates", apk)
            a.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        } catch (_: Exception) { _transfer.value = Transfer.Failed(Failure.INSTALLER) }
    }
    private fun ui(a: Activity, action: () -> Unit) = a.runOnUiThread { if (!a.isFinishing && !a.isDestroyed) action() }
}
