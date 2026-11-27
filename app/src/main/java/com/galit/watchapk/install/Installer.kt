package com.galit.watchapk.install

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import com.galit.watchapk.catalog.ApkPureDownload
import com.galit.watchapk.catalog.AppResult
import com.galit.watchapk.catalog.Http
import java.io.File
import java.util.zip.ZipFile

object Installer {

    /** Downloads [app] from its APKPure page, checks it, and starts the system install. Returns a status line. */
    fun install(context: Context, app: AppResult): String {
        val dir = File(context.cacheDir, "apks/${app.packageName}").apply { deleteRecursively(); mkdirs() }
        val downloadPage = ApkPureDownload.downloadPageUrl(Http.get(app.pageUrl))
            ?: error("Not available from APKPure: no direct APK download on its page")
        val fileUrl = ApkPureDownload.fileUrl(Http.get(downloadPage))
            ?: error("no file link on the download page")
        val isBundle = fileUrl.contains("/XAPK/")
        val file = ApkDownloader.download(fileUrl, File(dir, if (isBundle) "bundle.xapk" else "app.apk")) { Http.open(it) }
        val apks = if (isBundle) unpackApks(file, dir) else listOf(file)
        check(apks.isNotEmpty()) { "no APK in the download" }
        verify(context, app.packageName, apks)
        startSession(context, apks)
        return "Installing ${app.name}: confirm on the watch"
    }

    /** Installs a file downloaded by a WebView: a plain APK, or an .apkm / .xapk bundle. */
    fun installFile(context: Context, file: File, name: String): String {
        val isBundle = file.name.endsWith(".apkm") || file.name.endsWith(".xapk")
        val apks = if (isBundle) unpackApks(file, file.parentFile!!) else listOf(file)
        check(apks.isNotEmpty()) { "no APK in the download" }
        val packageName = context.packageManager.run {
            apks.firstNotNullOfOrNull { getPackageArchiveInfo(it.path, 0)?.packageName }
        } ?: error("no APK in the download is valid")
        verify(context, packageName, apks)
        startSession(context, apks)
        return "Installing $name: confirm on the watch"
    }

    /** Extracts the .apk entries of an XAPK bundle (a zip) into [dir]. */
    fun unpackApks(bundle: File, dir: File): List<File> {
        val out = mutableListOf<File>()
        ZipFile(bundle).use { zip ->
            for (entry in zip.entries()) {
                if (!entry.isDirectory && entry.name.endsWith(".apk")) {
                    val file = File(dir, File(entry.name).name)
                    zip.getInputStream(entry).use { input -> file.outputStream().use { input.copyTo(it) } }
                    out += file
                }
            }
        }
        return out
    }

    /**
     * Every APK must be for [packageName]. If the app is already installed, the
     * APK must be signed by the same certificate, so a re-signed copy is refused.
     */
    private fun verify(context: Context, packageName: String, apks: List<File>) {
        val pm = context.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        // Config splits do not parse on their own; the base APK carries the package and signer.
        val base = apks.firstOrNull { it.name == "$packageName.apk" }
            ?: apks.firstOrNull { pm.getPackageArchiveInfo(it.path, 0) != null }
            ?: error("no APK in the download is valid")
        val info = pm.getPackageArchiveInfo(base.path, flags)
            ?: error("${base.name} is not a valid APK")
        check(info.packageName == packageName) { "${base.name} is for ${info.packageName}, expected $packageName" }
        val certs = info.signingInfo?.apkContentsSigners?.map { it.toByteArray() }.orEmpty()
        check(certs.isNotEmpty()) { "APK has no signing certificate" }

        val installed = try {
            pm.getPackageInfo(packageName, flags).signingInfo?.apkContentsSigners
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        if (installed != null) {
            val ok = installed.any { ApkVerifier.signerMatches(certs, ApkVerifier.sha256Hex(it.toByteArray())) }
            check(ok) { "signature differs from the installed $packageName; refusing to replace it" }
        }
    }

    /** Writes the APKs into one PackageInstaller session; the system asks the user to confirm. */
    private fun startSession(context: Context, apks: List<File>) {
        val installer = context.packageManager.packageInstaller
        val id = installer.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL))
        installer.openSession(id).use { session ->
            for (apk in apks) {
                session.openWrite(apk.name, 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
            }
            val callback = PendingIntent.getBroadcast(
                context,
                id,
                Intent(context, InstallReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(callback.intentSender)
        }
    }
}
