package app.wisecloud.livetranslate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.wisecloud.livetranslate.SettingsStore

/**
 * Settings — the ONLY place the API key is ever typed.
 * Stored encrypted on the device (EncryptedSharedPreferences).
 * Never hardcoded, never in git, never pasted in chat.
 * Also: app UI language (Arabic / English / Portuguese) and the
 * Portuguese variant (Brazilian / European).
 */
@Composable
fun SettingsScreen(
    settings: SettingsStore,
    uiLang: String,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val s = stringsFor(uiLang)
    var apiKey by remember { mutableStateOf(settings.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var ptVariant by remember { mutableStateOf(settings.ptVariant) }
    var echoTarget by remember { mutableStateOf(settings.echoTargetLanguage) }
    var playback by remember { mutableStateOf(settings.playbackEnabled) }
    var lang by remember { mutableStateOf(settings.uiLang) }
    var savedMessage by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().background(Bg).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.ArrowBack, contentDescription = s.back, tint = Ink)
            }
            Text(s.settings, style = MaterialTheme.typography.titleLarge)
        }

        Spacer(Modifier.height(16.dp))

        Text(s.uiLanguage, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = lang == "ar",
                onClick = { lang = "ar" },
                colors = RadioButtonDefaults.colors(selectedColor = Teal)
            )
            Text("العربية", fontSize = 17.sp)
            Spacer(Modifier.size(12.dp))
            RadioButton(
                selected = lang == "en",
                onClick = { lang = "en" },
                colors = RadioButtonDefaults.colors(selectedColor = Teal)
            )
            Text("English", fontSize = 17.sp)
            Spacer(Modifier.size(12.dp))
            RadioButton(
                selected = lang == "pt",
                onClick = { lang = "pt" },
                colors = RadioButtonDefaults.colors(selectedColor = Teal)
            )
            Text("Português", fontSize = 17.sp)
        }

        Spacer(Modifier.height(16.dp))
        Text(s.apiKeyTitle, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(s.apiKeyHint, color = InkDim, fontSize = 15.sp)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it; savedMessage = false },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("AIza…", color = InkDim) },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None
                else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (showKey) "hide" else "show",
                        tint = InkDim
                    )
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Ink,
                unfocusedTextColor = Ink,
                focusedBorderColor = Teal,
                unfocusedBorderColor = Surface2,
                cursorColor = Teal
            )
        )

        Spacer(Modifier.height(20.dp))
        Text(s.ptVariant, style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = ptVariant == "pt-BR",
                onClick = { ptVariant = "pt-BR" },
                colors = RadioButtonDefaults.colors(selectedColor = Teal)
            )
            Text(s.ptBR, fontSize = 17.sp)
            Spacer(Modifier.size(16.dp))
            RadioButton(
                selected = ptVariant == "pt-PT",
                onClick = { ptVariant = "pt-PT" },
                colors = RadioButtonDefaults.colors(selectedColor = Teal)
            )
            Text(s.ptPT, fontSize = 17.sp)
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(s.playback, fontSize = 17.sp)
                Text(s.playbackHint, color = InkDim, fontSize = 14.sp)
            }
            Switch(
                checked = playback,
                onCheckedChange = { playback = it },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Teal)
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(s.echo, fontSize = 17.sp)
                Text(s.echoHint, color = InkDim, fontSize = 14.sp)
            }
            Switch(
                checked = echoTarget,
                onCheckedChange = { echoTarget = it },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Teal)
            )
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                settings.apiKey = apiKey
                settings.ptVariant = ptVariant
                settings.echoTargetLanguage = echoTarget
                settings.playbackEnabled = playback
                settings.uiLang = lang
                savedMessage = true
                onSaved()
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Teal, contentColor = Color.White)
        ) {
            Text(s.save, fontSize = 18.sp)
        }
        if (savedMessage) {
            Spacer(Modifier.height(10.dp))
            Text(s.saved, color = Teal, fontSize = 16.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        Spacer(Modifier.height(24.dp))
        Text(s.notes, color = InkDim, fontSize = 14.sp)
    }
}
