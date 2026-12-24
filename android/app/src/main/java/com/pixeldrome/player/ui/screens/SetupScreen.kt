package com.pixeldrome.player.ui.screens

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pixeldrome.player.R
import com.pixeldrome.player.ui.arcadeMessage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixeldrome.player.PixelDromeApp
import com.pixeldrome.player.data.ServerSettings
import com.pixeldrome.player.data.subsonic.SubsonicRepository
import com.pixeldrome.player.ui.components.PixelButton
import com.pixeldrome.player.ui.components.PixelTextField
import com.pixeldrome.player.ui.theme.PixelAmber
import com.pixeldrome.player.ui.theme.PixelBg
import com.pixeldrome.player.ui.theme.PixelCyan
import com.pixeldrome.player.ui.theme.PixelMagenta
import com.pixeldrome.player.ui.theme.PixelText
import com.pixeldrome.player.ui.theme.PixelTextDim
import kotlinx.coroutines.launch

data class SetupUiState(
    val baseUrl: String = "",
    val username: String = "",
    val password: String = "",
    val testing: Boolean = false,
    val error: String? = null,
    val done: Boolean = false,
)

class SetupViewModel(app: Application) : AndroidViewModel(app) {

    private val settingsRepository = (app as PixelDromeApp).container.settingsRepository

    var uiState by mutableStateOf(SetupUiState())
        private set

    fun onBaseUrlChange(value: String) {
        uiState = uiState.copy(baseUrl = value)
    }

    fun onUsernameChange(value: String) {
        uiState = uiState.copy(username = value)
    }

    fun onPasswordChange(value: String) {
        uiState = uiState.copy(password = value)
    }

    fun connect() {
        val rawUrl = uiState.baseUrl.trim()
        val baseUrl = when {
            rawUrl.isBlank() -> {
                uiState = uiState.copy(error = "SERVER URL REQUIRED")
                return
            }
            rawUrl.startsWith("http://") || rawUrl.startsWith("https://") -> rawUrl
            else -> "https://$rawUrl"
        }.trimEnd('/')

        uiState = uiState.copy(testing = true, error = null)
        viewModelScope.launch {
            val settings = ServerSettings(
                baseUrl = baseUrl,
                username = uiState.username.trim(),
                password = uiState.password,
            )
            SubsonicRepository(settings).ping()
                .onSuccess {
                    settingsRepository.save(settings)
                    settingsRepository.upsertProfile(settings) // remember for quick switch
                    uiState = uiState.copy(testing = false, done = true)
                }
                .onFailure {
                    com.pixeldrome.player.playback.UiSounds.play("error")
                    uiState = uiState.copy(
                        testing = false,
                        error = it.message?.uppercase() ?: "CONNECTION FAILED",
                    )
                }
        }
    }
}

@Composable
fun SetupScreen(
    onConnected: () -> Unit,
    viewModel: SetupViewModel = viewModel(),
) {
    val state = viewModel.uiState

    LaunchedEffect(state.done) {
        if (state.done) onConnected()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(PixelBg)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Spacer(Modifier.height(48.dp))
            Text(
                text = "PIXELDROME",
                style = MaterialTheme.typography.headlineSmall,
                color = PixelAmber,
            )
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.titleMedium,
                color = PixelCyan,
            )
            Spacer(Modifier.height(24.dp))

            Text(
                text = stringResource(R.string.connect_prompt),
                style = MaterialTheme.typography.bodyMedium,
                color = PixelTextDim,
                textAlign = TextAlign.Center,
            )

            PixelTextField(
                value = state.baseUrl,
                onValueChange = viewModel::onBaseUrlChange,
                label = stringResource(R.string.server_url),
                testTag = "field_url",
                modifier = Modifier.fillMaxWidth(),
            )
            PixelTextField(
                value = state.username,
                onValueChange = viewModel::onUsernameChange,
                label = stringResource(R.string.username),
                testTag = "field_username",
                modifier = Modifier.fillMaxWidth(),
            )
            PixelTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = stringResource(R.string.password),
                isPassword = true,
                testTag = "field_password",
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.error != null) {
                Text(
                    text = "✕ ${arcadeMessage(state.error)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PixelMagenta,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(8.dp))
            PixelButton(
                text = if (state.testing) stringResource(R.string.loading_rom) else stringResource(R.string.press_start),
                enabled = !state.testing,
                onClick = viewModel::connect,
                btnTag = "btn_connect",
            )
        }
    }
}
