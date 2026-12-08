package com.maxstream.dashboard

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.maxstream.dashboard.ui.DashboardApp
import java.awt.Dimension
import javax.imageio.ImageIO

fun main() = application {
    val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)
    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "MaxStream Dashboard",
    ) {
        window.minimumSize = Dimension(960, 640)
        runCatching {
            val iconStream = object {}.javaClass.getResourceAsStream("/icons/maxstream-dashboard.png")
            if (iconStream != null) {
                window.iconImage = ImageIO.read(iconStream)
            }
        }
        DashboardApp()
    }
}
