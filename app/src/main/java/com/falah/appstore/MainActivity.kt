package com.falah.appstore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    private val vm: StoreViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { StoreTheme { StoreScreen(vm) } }
    }

    override fun onResume() {
        super.onResume()
        vm.tick++
    }
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF), onPrimary = Color(0xFF00201C),
    primaryContainer = Color(0xFF123D38), onPrimaryContainer = Color(0xFF9CF1E4),
    secondary = Color(0xFFFF7A6B), onSecondary = Color(0xFF3A0A05),
    tertiary = Color(0xFFF5C451),
    background = Color(0xFF0B0F12), onBackground = Color(0xFFE6EDEE),
    surface = Color(0xFF131A1F), onSurface = Color(0xFFE6EDEE),
    onSurfaceVariant = Color(0xFF9AA8AD), error = Color(0xFFFF8A80),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F8F80), onPrimary = Color.White,
    primaryContainer = Color(0xFFD3F5F0), onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFFE0523F), onSecondary = Color.White,
    tertiary = Color(0xFF9A6B00),
    background = Color(0xFFF4F7F7), onBackground = Color(0xFF101617),
    surface = Color.White, onSurface = Color(0xFF101617),
    onSurfaceVariant = Color(0xFF55656A),
)

@Composable
fun StoreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}

@Composable
fun StoreScreen(vm: StoreViewModel) {
    var query by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!vm.configured) showSettings = true }
    val list = vm.items.filter { it.app.title.contains(query, ignoreCase = true) }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "> my_store",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        "${vm.items.size} apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { vm.refresh() }) { Icon(Icons.Default.Refresh, "Refresh") }
                IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "Settings") }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            if (vm.loading) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
            vm.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
            }
            if (list.isEmpty() && !vm.loading && vm.error == null) {
                Text(
                    "No APKs found in the folder yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(list, key = { it.app.key }) { item ->
                    AppCard(
                        item = item,
                        status = vm.status(item.app),
                        progress = vm.progress[item.app.key],
                        onClick = { vm.act(item.app) },
                    )
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            link = vm.folderLink,
            key = vm.apiKey,
            onSave = { l, k ->
                vm.saveConfig(l, k)
                showSettings = false
            },
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
fun AppCard(item: AppItem, status: Status, progress: Float?, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(cs.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = item.icon
                    if (icon != null) {
                        Image(
                            bitmap = icon.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Text(
                            item.app.title.take(1).uppercase(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = cs.onPrimaryContainer,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.app.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val v = if (item.app.version.isNotEmpty()) "v${item.app.version} · " else ""
                    Text(
                        v + "%.1f MB".format(item.app.apk.size / 1048576.0),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.tertiary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                val update = status == Status.Update
                Button(
                    onClick = onClick,
                    enabled = progress == null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (update) cs.secondary else cs.primary,
                        contentColor = if (update) cs.onSecondary else cs.onPrimary,
                    ),
                ) {
                    Text(if (progress != null) "${(progress * 100).toInt()}%" else status.name)
                }
            }
            if (item.desc.isNotEmpty()) {
                Text(
                    item.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
fun SettingsDialog(link: String, key: String, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var l by remember { mutableStateOf(link) }
    var k by remember { mutableStateOf(key) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Drive settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(l, { l = it }, label = { Text("Drive folder link") }, singleLine = true)
                OutlinedTextField(k, { k = it }, label = { Text("Drive API key") }, singleLine = true)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(l.trim(), k.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
