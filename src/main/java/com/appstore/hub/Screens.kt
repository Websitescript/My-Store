package com.appstore.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.grid.items as gridItems

private val FullSpan: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

// ---------------------------------------------------------------- Store (home)

@Composable
fun HomeScreen(vm: StoreViewModel, onOpen: (String) -> Unit, onReviewUpdates: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val all = vm.items
    val list = if (query.isBlank()) all else all.filter { it.app.title.contains(query, ignoreCase = true) }
    val updates = all.count { vm.status(it.app) == Status.Update }
    val latest = all.maxByOrNull { it.app.apk.modified }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = FullSpan) {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LogoMark(40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.app_name),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "${all.size} apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { vm.refresh() },
                    modifier = Modifier.clip(CircleShape).background(cs.surface),
                ) { Icon(Icons.Default.Refresh, "Refresh") }
            }
        }
        item(span = FullSpan) {
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedContainerColor = cs.surface,
                    unfocusedContainerColor = cs.surface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (vm.loading) {
            item(span = FullSpan) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
        vm.error?.let { e ->
            item(span = FullSpan) { Text(e, color = cs.error) }
        }
        if (updates > 0 && query.isBlank()) {
            item(span = FullSpan) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(cs.secondary.copy(alpha = 0.16f))
                        .clickable(onClick = onReviewUpdates)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (updates == 1) "1 update available" else "$updates updates available",
                            fontWeight = FontWeight.Bold,
                            color = cs.secondary,
                        )
                        Text("Tap to review", fontSize = 12.sp, color = cs.onSurfaceVariant)
                    }
                    Text("Review", fontWeight = FontWeight.SemiBold, color = cs.secondary)
                }
            }
        }
        if (latest != null && query.isBlank()) {
            item(span = FullSpan) {
                HeroCard(
                    item = latest,
                    status = vm.status(latest.app),
                    progress = vm.progress[latest.app.key],
                    onOpen = { onOpen(latest.app.key) },
                    onAction = { vm.act(latest.app) },
                )
            }
        }
        item(span = FullSpan) { SectionTitle(if (query.isBlank()) "All apps" else "Results") }
        if (list.isEmpty() && !vm.loading && vm.error == null) {
            item(span = FullSpan) {
                Text("No APKs found in the folder yet.", color = cs.onSurfaceVariant)
            }
        }
        gridItems(list, key = { it.app.key }) { item ->
            AppTile(
                item = item,
                status = vm.status(item.app),
                progress = vm.progress[item.app.key],
                onOpen = { onOpen(item.app.key) },
                onAction = { vm.act(item.app) },
            )
        }
    }
}

// ---------------------------------------------------------------- Installed

@Composable
fun InstalledScreen(vm: StoreViewModel, onOpen: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val rows = vm.items.map { it to vm.status(it.app) }.filter { it.second != Status.Install }
    val upd = rows.filter { it.second == Status.Update }
    val ok = rows.filter { it.second == Status.Open }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Text("Installed", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)) }
        if (rows.isEmpty()) {
            item {
                Text(
                    "Apps you install from this store show up here, with their updates.",
                    color = cs.onSurfaceVariant,
                )
            }
        }
        if (upd.isNotEmpty()) {
            item { SectionTitle("Updates (${upd.size})") }
            items(upd, key = { it.first.app.key }) { (item, st) ->
                AppRow(
                    item = item,
                    status = st,
                    progress = vm.progress[item.app.key],
                    onOpen = { onOpen(item.app.key) },
                    onAction = { vm.act(item.app) },
                )
            }
        }
        if (ok.isNotEmpty()) {
            item { SectionTitle("Up to date") }
            items(ok, key = { it.first.app.key }) { (item, st) ->
                AppRow(
                    item = item,
                    status = st,
                    progress = vm.progress[item.app.key],
                    onOpen = { onOpen(item.app.key) },
                    onAction = { vm.act(item.app) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Detail

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun DetailScreen(vm: StoreViewModel, item: AppItem, onBack: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val pair = paletteFor(item.app.key)
    val status = vm.status(item.app)
    val progress = vm.progress[item.app.key]

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(pair.second, cs.background)))
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(item, 96.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.app.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(metaOf(item), fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }
        Column(Modifier.padding(horizontal = 18.dp)) {
            ActionButton(status, progress, { vm.act(item.app) }, Modifier.fillMaxWidth(), 54.dp)
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
            vm.error?.let { Text(it, color = cs.error, modifier = Modifier.padding(top = 10.dp)) }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cs.surface)
                    .padding(vertical = 14.dp),
            ) {
                Stat("Version", item.app.version.ifEmpty { "-" }, Modifier.weight(1f))
                Stat("Size", "%.1f MB".format(item.app.apk.size / 1048576.0), Modifier.weight(1f))
                Stat("Updated", dateOf(item.app.apk.modified), Modifier.weight(1f))
            }
            if (item.desc.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SectionTitle("About")
                Spacer(Modifier.height(6.dp))
                Text(item.desc, color = cs.onSurfaceVariant)
            }
            val older = item.app.versions.drop(1)
            if (older.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                SectionTitle("Older versions")
                Text(
                    "Android can't install an older version over a newer one. Uninstall the app first (its data is erased).",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
                older.forEach { v ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(cs.surface)
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (v.version.isNotEmpty()) "v${v.version}" else v.file.name,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                dateOf(v.file.modified) + " · " + "%.1f MB".format(v.file.size / 1048576.0),
                                fontSize = 12.sp,
                                color = cs.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { vm.install(item.app, v) },
                            enabled = progress == null,
                        ) { Text("Install") }
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(32.dp))
        }
    }
}

// ---------------------------------------------------------------- Settings

@Composable
fun SettingsScreen(vm: StoreViewModel, onSaved: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    var link by remember { mutableStateOf(vm.folderLink) }
    var key by remember { mutableStateOf(vm.apiKey) }
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: ""
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Settings", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(cs.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Google Drive", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                "The store lists every APK in this folder. The folder must be shared as \"Anyone with the link: Viewer\".",
                fontSize = 12.sp,
                color = cs.onSurfaceVariant,
            )
            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                label = { Text("Drive folder link") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = key,
                onValueChange = { key = it },
                label = { Text("Drive API key") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    vm.saveConfig(link.trim(), key.trim())
                    onSaved()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = CircleShape,
            ) { Text("Save and refresh", fontWeight = FontWeight.SemiBold) }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(cs.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Installing apps", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                "Android asks once to allow installs from this store. Updates only work when every app is signed with the same key as the version already installed.",
                fontSize = 12.sp,
                color = cs.onSurfaceVariant,
            )
        }
        Text(
            stringResource(R.string.app_name) + if (version.isNotEmpty()) " v$version" else "",
            fontSize = 12.sp,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}
