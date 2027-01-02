package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rnfverse.rnfmusic.viewModel.CloudViewModel
import org.koin.compose.viewmodel.koinViewModel

/** Sync and account deletion for a signed-in RnfMusic account (auto-syncs every 1 minute while open and on changes). */
@Composable
fun CloudSection(viewModel: CloudViewModel = koinViewModel()) {
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("RnfMusic cloud", style = MaterialTheme.typography.titleMedium)
        Text(
            "Automatically syncs your likes, follows, playlists, notifications, profile, and settings every 1 minute and whenever something changes (replacing the old copy automatically). YouTube logins are never uploaded.",
            style = MaterialTheme.typography.bodySmall,
        )
        CloudButton("Sync now", busy) { viewModel.sync() }
        if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.bodySmall)
        TextButton(
            enabled = !busy,
            onClick = { confirm = "Delete your cloud data and account? This cannot be undone." to { viewModel.deleteAccount() } },
        ) {
            Text("Delete account and cloud data", color = MaterialTheme.colorScheme.error)
        }
    }

    confirm?.let { (question, action) ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            text = { Text(question) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    action()
                }) { Text("Yes") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CloudButton(
    label: String,
    disabled: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick = onClick, enabled = !disabled, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = LocalContentColor.current)
    }
}
