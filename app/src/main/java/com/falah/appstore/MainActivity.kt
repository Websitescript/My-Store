package com.falah.appstore

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
    surface = Color(0xFF151D23), onSurface = Color(0xFFE6EDEE),
    surfaceVariant = Color(0xFF1E2830), onSurfaceVariant = Color(0xFF9AA8AD),
    error = Color(0xFFFF8A80),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F8F80), onPrimary = Color.White,
    primaryContainer = Color(0xFFD3F5F0), onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFFE0523F), onSecondary = Color.White,
    tertiary = Color(0xFF9A6B00),
    background = Color(0xFFF4F7F7), onBackground = Color(0xFF101617),
    surface = Color.White, onSurface = Color(0xFF101617),
    surfaceVariant = Color(0xFFE6EEEE), onSurfaceVariant = Color(0xFF55656A),
    error = Color(0xFFB3261E),
)

@Composable
fun StoreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content,
    )
}

private val tilePalette = listOf(
    Color(0xFF2DD4BF) to Color(0xFF0F8F80),
    Color(0xFFFF7A6B) to Color(0xFFE0523F),
    Color(0xFFF5C451) to Color(0xFFD08A00),
    Color(0xFF8B9CFF) to Color(0xFF5468E0),
    Color(0xFFC084FC) to Color(0xFF8B45D9),
)

@Composable
private fun LogoCell(s: Dp, c: Color) {
    Box(Modifier.size(s).clip(RoundedCornerShape(s / 4)).background(c))
}

@Composable
fun LogoMark(size: Dp = 42.dp) {
    val cs = MaterialTheme.colorScheme
    val gap = size / 10
    val cell = (size - gap) / 2
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            LogoCell(cell, cs.primary)
            LogoCell(cell, cs.secondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            LogoCell(cell, cs.tertiary)
            LogoCell(cell, cs.onBackground.copy(alpha = 0.85f))
        }
    }
}

@Composable
fun StoreScreen(vm: StoreViewModel) {
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!vm.configured) showSettings = true }
    val list = vm.items.filter { it.app.title.contains(query, ignoreCase = true) }

    Scaffold(containerColor = cs.background) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(horizontal = 18.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LogoMark()
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.app_name),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cs.onBackground,
                    )
                    Text(
                        "${vm.items.size} apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { vm.refresh() },
                    modifier = Modifier.clip(CircleShape).background(cs.surface),
                ) { Icon(Icons.Default.Refresh, "Refresh") }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = { showSettings = true },
                    modifier = Modifier.clip(CircleShape).background(cs.surface),
                ) { Icon(Icons.Default.Settings, "Settings") }
            }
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
            if (vm.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp))
            }
            vm.error?.let {
                Text(it, color = cs.error, modifier = Modifier.padding(top = 14.dp))
            }
            if (list.isEmpty() && !vm.loading && vm.error == null) {
                Text(
                    "No APKs found in the folder yet.",
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
    val pair = tilePalette[(item.app.key.hashCode() and 0x7fffffff) % tilePalette.size]
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cs.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(pair.first, pair.second))),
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
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.app.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (item.app.version.isNotEmpty()) {
                            Surface(shape = RoundedCornerShape(8.dp), color = cs.primaryContainer) {
                                Text(
                                    "v${item.app.version}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.onPrimaryContainer,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            "%.1f MB".format(item.app.apk.size / 1048576.0),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                val label = if (progress != null) "${(progress * 100).toInt()}%" else status.name
                if (status == Status.Open && progress == null) {
                    FilledTonalButton(onClick = onClick, shape = CircleShape) { Text(label) }
                } else {
                    val update = status == Status.Update
                    Button(
                        onClick = onClick,
                        enabled = progress == null,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (update) cs.secondary else cs.primary,
                            contentColor = if (update) cs.onSecondary else cs.onPrimary,
                        ),
                    ) { Text(label) }
                }
            }
            if (item.desc.isNotEmpty()) {
                Text(
                    item.desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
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
