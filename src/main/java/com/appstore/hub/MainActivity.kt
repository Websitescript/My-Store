package com.appstore.hub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

class MainActivity : ComponentActivity() {
    private val vm: StoreViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { StoreTheme { StoreRoot(vm) } }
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

@Composable
fun StoreRoot(vm: StoreViewModel) {
    val cs = MaterialTheme.colorScheme
    var tab by rememberSaveable { mutableStateOf(if (vm.configured) 0 else 2) }
    var detailKey by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = detailKey != null) { detailKey = null }
    BackHandler(enabled = detailKey == null && tab != 0) { tab = 0 }

    val detail = detailKey?.let { k -> vm.items.firstOrNull { it.app.key == k } }
    val updates = vm.items.count { vm.status(it.app) == Status.Update }

    if (detail != null) {
        Surface(Modifier.fillMaxSize(), color = cs.background, contentColor = cs.onBackground) {
            DetailScreen(vm, detail) { detailKey = null }
        }
    } else {
        val itemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = cs.onPrimaryContainer,
            selectedTextColor = cs.primary,
            indicatorColor = cs.primaryContainer,
        )
        Scaffold(
            containerColor = cs.background,
            bottomBar = {
                NavigationBar(containerColor = cs.surface) {
                    NavigationBarItem(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        icon = { Icon(Icons.Default.Home, null) },
                        label = { Text("Store") },
                        colors = itemColors,
                    )
                    NavigationBarItem(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        icon = {
                            BadgedBox(badge = { if (updates > 0) Badge { Text("$updates") } }) {
                                Icon(Icons.Default.CheckCircle, null)
                            }
                        },
                        label = { Text("Installed") },
                        colors = itemColors,
                    )
                    NavigationBarItem(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        icon = { Icon(Icons.Default.Settings, null) },
                        label = { Text("Settings") },
                        colors = itemColors,
                    )
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> HomeScreen(vm, onOpen = { detailKey = it }, onReviewUpdates = { tab = 1 })
                    1 -> InstalledScreen(vm, onOpen = { detailKey = it })
                    else -> SettingsScreen(vm, onSaved = { tab = 0 })
                }
            }
        }
    }
}
