package com.galit.watchapk.ui

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.Text
import com.galit.watchapk.catalog.Http
import com.galit.watchapk.install.ApkDownloader
import com.galit.watchapk.install.Installer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val APKMIRROR_HOME = "https://www.apkmirror.com/"

/**
 * APKMirror in a WebView, so its Cloudflare check runs in a real browser.
 * When the user taps a download, the file is fetched with the WebView's
 * cookies and handed to the system installer.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ApkMirrorScreen(onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var status by remember { mutableStateOf("") }
    val webViewAvailable = remember { runCatching { WebView(context) }.isSuccess }

    BackHandler(onBack = onClose)

    Column(modifier = Modifier.fillMaxSize()) {
        if (status.isNotEmpty()) {
            Text(status, textAlign = TextAlign.Center, fontSize = 12.sp, color = Color.White)
        }
        if (!webViewAvailable) {
            Text(
                "APKMirror needs a WebView, and this watch has none installed.",
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                color = Color.White,
            )
        } else AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                        val name = URLUtil.guessFileName(url, contentDisposition, mimeType)
                        status = "Downloading $name..."
                        val cookies = CookieManager.getInstance().getCookie(url)
                        scope.launch {
                            status = try {
                                withContext(Dispatchers.IO) {
                                    val dir = File(ctx.cacheDir, "apks/web").apply { deleteRecursively(); mkdirs() }
                                    val file = ApkDownloader.download(url, File(dir, name)) {
                                        Http.open(it, cookies, userAgent)
                                    }
                                    Installer.installFile(context, file, name)
                                }
                            } catch (e: Exception) {
                                "Failed: ${e.message}"
                            }
                        }
                    }
                    loadUrl(APKMIRROR_HOME)
                }
            },
        )
        Chip(onClick = onClose, label = { Text("Close") }, modifier = Modifier.fillMaxWidth())
    }
}
