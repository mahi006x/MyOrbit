package com.myorbit.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.myorbit.app.notifications.NotificationScheduler
import com.myorbit.app.util.PlatformFileActions

class MainActivity : ComponentActivity() {

    private var pendingSaveContent: String = ""
    private var pendingSaveCallback: ((Result<String>) -> Unit)? = null
    private var pendingOpenCallback: ((Result<String>) -> Unit)? = null

    private val createDocLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val cb = pendingSaveCallback
        pendingSaveCallback = null
        val uri = result.data?.data
        if (result.resultCode != Activity.RESULT_OK || uri == null) {
            cb?.invoke(Result.failure(IllegalStateException("Save cancelled.")))
            return@registerForActivityResult
        }
        try {
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(pendingSaveContent.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Unable to open output stream.")
            cb?.invoke(Result.success(uri.lastPathSegment ?: uri.toString()))
        } catch (e: Throwable) {
            cb?.invoke(Result.failure(e))
        }
    }

    private val openDocLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val cb = pendingOpenCallback
        pendingOpenCallback = null
        val uri = result.data?.data
        if (result.resultCode != Activity.RESULT_OK || uri == null) {
            cb?.invoke(Result.failure(IllegalStateException("Open cancelled.")))
            return@registerForActivityResult
        }
        try {
            val text = contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: throw IllegalStateException("Unable to read selected file.")
            cb?.invoke(Result.success(text))
        } catch (e: Throwable) {
            cb?.invoke(Result.failure(e))
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Permissions are checked before posting notifications */ }

    private val fileActions = object : PlatformFileActions {
        override fun saveTextFile(
            suggestedName: String,
            mimeType: String,
            content: String,
            onResult: (Result<String>) -> Unit,
        ) {
            pendingSaveContent = content
            pendingSaveCallback = onResult
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = mimeType
                putExtra(Intent.EXTRA_TITLE, suggestedName)
            }
            createDocLauncher.launch(intent)
        }

        override fun openTextFile(
            mimeType: String,
            onResult: (Result<String>) -> Unit,
        ) {
            pendingOpenCallback = onResult
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = mimeType
            }
            openDocLauncher.launch(intent)
        }
    }

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val myOrbitApp = application as MyOrbitApplication

        setContent {
            val dependencies by myOrbitApp.dependencies.collectAsState()
            LaunchedEffect(dependencies) {
                val deps = dependencies ?: return@LaunchedEffect
                kotlinx.coroutines.flow.combine(
                    deps.habitRepository.observeAllHabits(),
                    deps.taskRepository.observeAllTasks(),
                    deps.settingsRepository.observeSettings(),
                ) { _, _, _ -> Unit }
                    .collect {
                        NotificationScheduler.syncAll(applicationContext, deps.database)
                    }
            }
            App(
                dependencies = dependencies,
                fileActions = fileActions,
                onSyncReminders = {
                    ensureNotificationPermission()
                    dependencies?.let { NotificationScheduler.syncAll(applicationContext, it.database) }
                },
            )
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
