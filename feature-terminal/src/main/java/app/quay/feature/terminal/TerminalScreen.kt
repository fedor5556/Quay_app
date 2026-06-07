package app.quay.feature.terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.quay.client.core.ssh.SshAuth
import app.quay.client.core.ssh.SshTarget
import app.quay.client.core.terminal.TerminalColors
import app.quay.client.core.terminal.TerminalView
import app.quay.client.core.terminal.rememberTerminalController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(
    target: SshTarget,
    auth: SshAuth,
    onBack: () -> Unit,
    viewModel: TerminalViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val controller = rememberTerminalController()

    // Connect once; survives configuration changes so we don't reconnect on rotate.
    var started by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!started) {
            started = true
            viewModel.connect(target, auth)
        }
    }

    val title = (state as? TerminalUiState.Connected)?.title ?: "${target.username}@${target.host}"
    val subtitle = (state as? TerminalUiState.Connected)?.hostKey

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.disconnect(); onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { controller.focusAndShowKeyboard() }) {
                        Icon(Icons.Filled.Keyboard, contentDescription = "Show keyboard")
                    }
                    IconButton(onClick = { viewModel.disconnect() }) {
                        Icon(Icons.Filled.LinkOff, contentDescription = "Disconnect")
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (val s = state) {
                TerminalUiState.Connecting -> Centered {
                    CircularProgressIndicator()
                    Text("Connecting to ${target.host}…")
                }

                is TerminalUiState.Failed -> Centered {
                    Text("Couldn't connect", style = MaterialTheme.typography.titleMedium)
                    Text(s.message, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = { viewModel.connect(target, auth) }) { Text("Retry") }
                }

                TerminalUiState.Disconnected -> Centered {
                    Text("Disconnected")
                    TextButton(onClick = { viewModel.connect(target, auth) }) { Text("Reconnect") }
                }

                is TerminalUiState.Connected -> {
                    LaunchedEffect(s.session) { controller.focusAndShowKeyboard() }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .imePadding()
                            .navigationBarsPadding(),
                    ) {
                        TerminalView(
                            session = s.session,
                            controller = controller,
                            colors = TerminalColors.Dark,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                        TerminalKeyRow(
                            controller = controller,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { content() }
    }
}
