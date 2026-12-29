package id.neotica.neostore.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberDialogState
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import id.neotica.neostore.admin.config.BuildConfig
import id.neotica.neostore.admin.di.initializeKoin
import id.neotica.neostore.admin.ui.components.ButtonBasic
import id.neotica.neostore.admin.ui.components.DarkBackground
import id.neotica.neostore.admin.ui.components.DarkPrimary
import id.neotica.neostore.admin.ui.components.TransparentText20
import id.neotica.neostore.admin.ui.components.TransparentText40
import id.neotica.neostore.admin.ui.theme.HoloMarketTheme
import id.neotica.toast.setComposeWindowProvider
import neostoreadmin.composeapp.generated.resources.Res
import neostoreadmin.composeapp.generated.resources.app_icon
import neostoreadmin.composeapp.generated.resources.neotica_logo
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.painterResource
import java.awt.Desktop
import java.util.prefs.Preferences

private const val APP_NAME = "HoloMarket Console"
private const val TITLE_BAR_HEIGHT_DP = 28
private const val DEFAULT_WIDTH = 1280
private const val DEFAULT_HEIGHT = 820
private const val WINDOW_PREFS_NODE = "id/neotica/holomarket/console/window"

private val isMacOs: Boolean
    get() = System.getProperty("os.name").orEmpty().startsWith("Mac", ignoreCase = true)

fun main() {
    if (isMacOs) {
        System.setProperty("apple.awt.application.name", APP_NAME)
        System.setProperty("apple.awt.application.appearance", "NSAppearanceNameDarkAqua")
    }

    application {
        initializeKoin()
        val prefs = remember { Preferences.userRoot().node(WINDOW_PREFS_NODE) }
        val windowState = rememberWindowState(
            position = remember { loadWindowPosition(prefs) },
            size = remember { loadWindowSize(prefs) }
        )
        var showAbout by remember { mutableStateOf(false) }

        Window(
            onCloseRequest = {
                saveWindowState(windowState, prefs)
                exitApplication()
            },
            state = windowState,
            title = APP_NAME,
            icon = painterResource(Res.drawable.app_icon)
        ) {
            DisposableEffect(Unit) {
                onDispose { saveWindowState(windowState, prefs) }
            }
            if (isMacOs) {
                LaunchedEffect(Unit) {
                    window.rootPane.putClientProperty("apple.awt.fullWindowContent", true)
                    window.rootPane.putClientProperty("apple.awt.transparentTitleBar", true)
                    window.rootPane.putClientProperty("apple.awt.windowTitleVisible", false)
                    window.rootPane.revalidate()
                    window.rootPane.repaint()
                }
                LaunchedEffect(Unit) {
                    if (Desktop.isDesktopSupported()) {
                        val desktop = Desktop.getDesktop()
                        if (desktop.isSupported(Desktop.Action.APP_ABOUT)) {
                            desktop.setAboutHandler { showAbout = true }
                        }
                    }
                }
            }

            MenuBar {
                Menu("File") {
                    Item(
                        text = "Close Window",
                        shortcut = KeyShortcut(Key.W, meta = isMacOs, ctrl = !isMacOs),
                        onClick = {
                            saveWindowState(windowState, prefs)
                            exitApplication()
                        }
                    )
                }
                Menu("Help") {
                    Item(
                        text = "About $APP_NAME",
                        onClick = { showAbout = true }
                    )
                }
            }

            setComposeWindowProvider { window }
            setSingletonImageLoaderFactory { context ->
                ImageLoader.Builder(context)
                    .components {
                        add(KtorNetworkFetcherFactory())
                    }
                    .crossfade(true)
                    .build()
            }

            if (isMacOs) {
                Box(modifier = Modifier.fillMaxSize().background(DarkBackground)) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Spacer(modifier = Modifier.fillMaxWidth().height(TITLE_BAR_HEIGHT_DP.dp))
                        Box(modifier = Modifier.fillMaxSize()) {
                            App()
                        }
                    }
                    WindowDraggableArea(
                        modifier = Modifier.fillMaxWidth().height(TITLE_BAR_HEIGHT_DP.dp)
                    )
                }
            } else {
                App()
            }

            if (showAbout) {
                DialogWindow(
                    onCloseRequest = { showAbout = false },
                    title = "About $APP_NAME",
                    icon = painterResource(Res.drawable.app_icon),
                    state = rememberDialogState(width = 420.dp, height = 440.dp),
                    resizable = false
                ) {
                    AboutContent(onClose = { showAbout = false })
                }
            }
        }
    }
}

@Composable
private fun AboutContent(onClose: () -> Unit) {
    HoloMarketTheme {
        val appIcon = imageResource(Res.drawable.app_icon)
        val neoticaLogo = imageResource(Res.drawable.neotica_logo)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                bitmap = appIcon,
                contentDescription = APP_NAME,
                modifier = Modifier.size(96.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = APP_NAME,
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Version ${BuildConfig.APP_VERSION}",
                color = TransparentText40,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    bitmap = neoticaLogo,
                    contentDescription = "Neotica",
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Powered and generated by Neotica",
                    color = TransparentText20,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            val uriHandler = LocalUriHandler.current
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                AboutLink("Website", "https://neotica.id/holomarket") { uriHandler.openUri(it) }
                AboutLink("Discord", "https://discord.gg/42k7e4HPj") { uriHandler.openUri(it) }
            }
            Spacer(modifier = Modifier.height(22.dp))
            ButtonBasic("Close", onClose)
        }
    }
}

@Composable
private fun AboutLink(text: String, url: String, onOpen: (String) -> Unit) {
    Text(
        text = text,
        color = DarkPrimary,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clickable { onOpen(url) }
    )
}

private fun loadWindowSize(prefs: Preferences): DpSize {
    val savedWidth = prefs.getInt("width", 0)
    val savedHeight = prefs.getInt("height", 0)
    val width = if (savedWidth > 0) savedWidth else DEFAULT_WIDTH
    val height = if (savedHeight > 0) savedHeight else DEFAULT_HEIGHT
    return DpSize(width.dp, height.dp)
}

private fun loadWindowPosition(prefs: Preferences): WindowPosition {
    if (!prefs.getBoolean("hasPosition", false)) return WindowPosition.PlatformDefault
    val x = prefs.getInt("x", 0)
    val y = prefs.getInt("y", 0)
    return WindowPosition.Absolute(x.dp, y.dp)
}

private fun saveWindowState(state: WindowState, prefs: Preferences) {
    runCatching {
        prefs.putInt("width", state.size.width.value.toInt())
        prefs.putInt("height", state.size.height.value.toInt())
        val position = state.position
        if (position is WindowPosition.Absolute) {
            prefs.putBoolean("hasPosition", true)
            prefs.putInt("x", position.x.value.toInt())
            prefs.putInt("y", position.y.value.toInt())
        }
        prefs.flush()
    }
}
