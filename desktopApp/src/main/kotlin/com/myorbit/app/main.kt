package com.myorbit.app

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.myorbit.app.data.db.DatabaseDriverFactory
import com.myorbit.app.di.MyOrbitDependencies
import com.myorbit.app.util.PlatformFileActions
import java.io.File
import javax.imageio.ImageIO
import javax.swing.JFileChooser
import javax.swing.SwingUtilities

fun main() {
    // Initialize the single process-scoped database and repository outside Compose UI.
    val dependencies = try {
        MyOrbitDependencies.create(
            driverFactory = DatabaseDriverFactory(),
        )
    } catch (e: Throwable) {
        System.err.println("MyOrbit database initialization failed: ${e.message}")
        e.printStackTrace()
        throw e
    }

    val desktopFileActions = object : PlatformFileActions {
        override fun saveTextFile(
            suggestedName: String,
            mimeType: String,
            content: String,
            onResult: (Result<String>) -> Unit,
        ) {
            SwingUtilities.invokeLater {
                try {
                    val chooser = JFileChooser().apply {
                        dialogTitle = "Save MyOrbit File"
                        selectedFile = File(suggestedName)
                    }
                    val choice = chooser.showSaveDialog(null)
                    if (choice == JFileChooser.APPROVE_OPTION && chooser.selectedFile != null) {
                        val file = chooser.selectedFile
                        file.writeText(content, Charsets.UTF_8)
                        onResult(Result.success(file.absolutePath))
                    } else {
                        onResult(Result.failure(IllegalStateException("Save cancelled.")))
                    }
                } catch (e: Throwable) {
                    onResult(Result.failure(e))
                }
            }
        }

        override fun openTextFile(
            mimeType: String,
            onResult: (Result<String>) -> Unit,
        ) {
            SwingUtilities.invokeLater {
                try {
                    val chooser = JFileChooser().apply {
                        dialogTitle = "Open MyOrbit Backup File"
                    }
                    val choice = chooser.showOpenDialog(null)
                    if (choice == JFileChooser.APPROVE_OPTION && chooser.selectedFile != null) {
                        val text = chooser.selectedFile.readText(Charsets.UTF_8)
                        onResult(Result.success(text))
                    } else {
                        onResult(Result.failure(IllegalStateException("Open cancelled.")))
                    }
                } catch (e: Throwable) {
                    onResult(Result.failure(e))
                }
            }
        }
    }

    val windowIcon = try {
        val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("myorbit-icon.png")
        stream?.use { BitmapPainter(ImageIO.read(it).toComposeImageBitmap()) }
    } catch (e: Throwable) {
        System.err.println("Failed to load MyOrbit window icon: ${e.message}")
        null
    }

    application {
        Window(
            onCloseRequest = {
                try {
                    dependencies.close()
                } catch (closeError: Throwable) {
                    System.err.println("Failed to close MyOrbit database: ${closeError.message}")
                }
                exitApplication()
            },
            title = "MyOrbit",
            icon = windowIcon,
        ) {
            App(
                dependencies = dependencies,
                fileActions = desktopFileActions,
            )
        }
    }
}
