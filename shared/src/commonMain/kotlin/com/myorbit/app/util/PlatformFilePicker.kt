package com.myorbit.app.util

/**
 * Platform-native file picker actions for local backup export/import and CSV export.
 * - Android: Storage Access Framework (CreateDocument / OpenDocument) from MainActivity.
 * - Windows Desktop: Swing JFileChooser dialogs.
 */
interface PlatformFileActions {
    fun saveTextFile(
        suggestedName: String,
        mimeType: String,
        content: String,
        onResult: (Result<String>) -> Unit,
    )

    fun openTextFile(
        mimeType: String,
        onResult: (Result<String>) -> Unit,
    )
}
