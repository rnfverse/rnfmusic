package com.rnfverse.rnfmusic.expect.ui

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform.getKoin
import java.io.File

@Composable
actual fun localSongsPicker(onResult: (List<String>) -> Unit): LocalSongsLauncher {
    val context = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            onResult(
                uris.map { uri ->
                    // Keep read access after the app restarts.
                    runCatching {
                        context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    uri.toString()
                },
            )
        }
    return object : LocalSongsLauncher {
        override fun launch() {
            launcher.launch(arrayOf("audio/*"))
        }
    }
}

actual suspend fun readLocalSongMeta(uri: String): LocalSongMeta =
    withContext(Dispatchers.IO) {
        val context: Context = getKoin().get()
        val parsed = Uri.parse(uri)
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var duration = 0L
        var artwork: String? = null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, parsed)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist =
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.embeddedPicture?.let { bytes ->
                val file = File(context.filesDir, "local_art/${uri.hashCode()}.jpg")
                file.parentFile?.mkdirs()
                file.writeBytes(bytes)
                artwork = Uri.fromFile(file).toString()
            }
        } catch (_: Exception) {
            // Unreadable tags: fall back to the file name below.
        } finally {
            runCatching { retriever.release() }
        }
        LocalSongMeta(
            title = title?.takeIf { it.isNotBlank() } ?: displayName(context, parsed),
            artist = artist?.takeIf { it.isNotBlank() } ?: "Unknown artist",
            album = album?.takeIf { it.isNotBlank() },
            durationMs = duration,
            artworkUri = artwork,
        )
    }

private fun displayName(
    context: Context,
    uri: Uri,
): String {
    val name =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment ?: "Song"
    return name.substringBeforeLast('.', name)
}
