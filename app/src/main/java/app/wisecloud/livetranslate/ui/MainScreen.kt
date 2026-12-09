package app.wisecloud.livetranslate.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wisecloud.livetranslate.ChatMessage
import app.wisecloud.livetranslate.LangPair
import app.wisecloud.livetranslate.LiveTranslateViewModel
import app.wisecloud.livetranslate.SessionState
import app.wisecloud.livetranslate.TranslatorUiState

/**
 * Main screen. The user picks ONE pair once (3 big chips). After that there
 * is NO direction button: each turn the app auto-detects which of the two
 * languages is spoken and translates to the other, out loud on speakerphone.
 */
@Composable
fun MainScreen(
    state: TranslatorUiState,
    viewModel: LiveTranslateViewModel,
    onOpenSettings: () -> Unit
) {
    val s = stringsFor(state.uiLang)
    var micDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micDenied = false
            viewModel.toggleListening()
        } else {
            micDenied = true
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(state.history.size) {
        if (state.history.isNotEmpty()) listState.animateScrollToItem(state.history.size - 1)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Bg).padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(s.appTitle, style = MaterialTheme.typography.titleLarge)
                Text(s.appSubtitle, color = InkDim, fontSize = 15.sp)
            }
            StatusChip(state.sessionState, s)
            IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Settings, contentDescription = s.settings, tint = Ink)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Pair picker — picked once, not per sentence.
        Text(s.pairLabel, color = InkDim, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LangPair.entries.forEach { pair ->
                PairButton(
                    label = pair.label(),
                    selected = state.pair == pair,
                    modifier = Modifier.fillMaxWidth()
                ) { viewModel.setPair(pair) }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(s.autoDetectNote, color = Gold, fontSize = 15.sp, lineHeight = 22.sp)

        Spacer(Modifier.height(10.dp))

        // Timer + mic level
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatTime(state.elapsedSeconds),
                color = InkDim,
                fontSize = 16.sp,
                modifier = Modifier.width(64.dp)
            )
            LinearProgressIndicator(
                progress = { state.audioLevel },
                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = Teal,
                trackColor = Surface2
            )
        }

        if (!state.hasApiKey) {
            Spacer(Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Surface2),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    s.noKey,
                    modifier = Modifier.padding(14.dp),
                    color = Gold,
                    fontSize = 16.sp
                )
            }
        }

        state.errorMessage?.let { msg ->
            Spacer(Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Surface2),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(msg, color = Danger, fontSize = 16.sp)
                    TextButton(onClick = { viewModel.dismissError() }) {
                        Text(s.ok, color = Ink)
                    }
                }
            }
        }

        if (micDenied) {
            Spacer(Modifier.height(10.dp))
            Text(s.micDenied, color = Danger, fontSize = 16.sp)
        }

        // Live (in-progress) turn
        if (state.liveSourceText.isNotEmpty() || state.liveTranslatedText.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LiveBubble(state.liveSourceText, state.liveTranslatedText)
        }

        // History
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.history, key = { it.id }) { msg -> MessageBubble(msg) }
            if (state.history.isEmpty() && state.liveSourceText.isEmpty()) {
                item {
                    Text(
                        s.emptyHint,
                        color = InkDim,
                        fontSize = 17.sp,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }
            }
        }

        // Big mic button + clear history
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (state.isListening) {
                        viewModel.toggleListening()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(if (state.isListening) Danger else Teal)
            ) {
                Icon(
                    imageVector = if (state.isListening) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = s.tapMic,
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(
                onClick = { viewModel.clearHistory() },
                enabled = state.history.isNotEmpty()
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = InkDim)
                Spacer(Modifier.width(6.dp))
                Text(s.clearHistory, color = InkDim)
            }
        }
        Text(
            if (state.isListening) s.listening else s.tapMicToStart,
            color = InkDim,
            fontSize = 15.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}

@Composable
private fun StatusChip(sessionState: SessionState, s: UiStrings) {
    val (label, color) = when (sessionState) {
        SessionState.LIVE -> s.statusLive to Teal
        SessionState.CONNECTING -> s.statusConnecting to Gold
        SessionState.RECONNECTING -> s.statusReconnecting to Gold
        SessionState.ERROR -> s.statusError to Danger
        SessionState.IDLE -> s.statusIdle to InkDim
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Surface2)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PairButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Teal else Surface2,
            contentColor = Ink
        )
    ) {
        Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(msg.sourceText, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(6.dp))
            Text(
                msg.translatedText,
                style = MaterialTheme.typography.bodyLarge,
                color = Gold,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun LiveBubble(source: String, translated: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface2),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text("…", color = Teal, fontWeight = FontWeight.Bold)
            if (source.isNotEmpty()) Text(source, style = MaterialTheme.typography.bodyLarge)
            if (translated.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(translated, style = MaterialTheme.typography.bodyLarge, color = Gold)
            }
        }
    }
}

private fun formatTime(totalSeconds: Long): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return "%02d:%02d".format(m, s)
}
