package com.galit.watchapk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ScalingLazyColumn
import androidx.wear.compose.material.Text
import com.galit.watchapk.catalog.ApkPureSearch
import com.galit.watchapk.catalog.AppResult
import com.galit.watchapk.catalog.Http
import com.galit.watchapk.install.Installer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URLEncoder

@Composable
fun WatchApp() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<AppResult>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<AppResult?>(null) }
    var installStatus by remember { mutableStateOf("") }
    var showApkMirror by remember { mutableStateOf(false) }

    if (showApkMirror) {
        ApkMirrorScreen(onClose = { showApkMirror = false })
        return
    }

    fun search() {
        scope.launch {
            busy = true
            status = "Searching..."
            try {
                val url = "https://apkpure.com/search?q=" + URLEncoder.encode(query.trim(), "UTF-8")
                results = withContext(Dispatchers.IO) { ApkPureSearch.parse(Http.get(url)) }
                status = if (results.isEmpty()) "No apps found" else ""
            } catch (e: Exception) {
                status = "Search failed: ${e.message}"
            }
            busy = false
        }
    }

    val app = selected
    if (app != null) {
        DetailScreen(
            app = app,
            busy = busy,
            status = installStatus,
            onBack = { selected = null },
            onInstall = {
                scope.launch {
                    busy = true
                    installStatus = "Downloading..."
                    installStatus = try {
                        withContext(Dispatchers.IO) { Installer.install(context, app) }
                    } catch (e: Exception) {
                        "Failed: ${e.message}"
                    }
                    busy = false
                }
            },
        )
        return
    }

    ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { if (query.isNotBlank() && !busy) search() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF2A2E35), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text("Search apps", color = Color.Gray)
                        inner()
                    }
                },
            )
        }
        item {
            Chip(
                onClick = { search() },
                enabled = !busy && query.isNotBlank(),
                label = { Text("Search") },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Chip(
                onClick = { showApkMirror = true },
                label = { Text("Open APKMirror") },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (status.isNotEmpty()) {
            item { Text(status, textAlign = TextAlign.Center, color = Color.Gray) }
        }
        items(results.size) { i ->
            val result = results[i]
            Chip(
                onClick = {
                    installStatus = ""
                    selected = result
                },
                label = { Text(result.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                secondaryLabel = { Text(result.developer, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DetailScreen(
    app: AppResult,
    busy: Boolean,
    status: String,
    onBack: () -> Unit,
    onInstall: () -> Unit,
) {
    ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
        item { Text(app.name, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        item { Text(app.developer, textAlign = TextAlign.Center, color = Color.Gray, maxLines = 1) }
        item {
            val mb = "%.0f".format(app.fileSizeBytes / 1_000_000.0)
            Text("${app.version}  ·  $mb MB", textAlign = TextAlign.Center, color = Color.Gray)
        }
        item {
            Button(onClick = onInstall, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text("Install")
            }
        }
        if (status.isNotEmpty()) {
            item { Text(status, textAlign = TextAlign.Center) }
        }
        item {
            Chip(onClick = onBack, label = { Text("Back") }, modifier = Modifier.fillMaxWidth())
        }
    }
}
