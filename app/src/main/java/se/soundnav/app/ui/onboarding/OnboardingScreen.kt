package se.soundnav.app.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.ui.theme.SoundnavPurpleLight

@Composable
fun OnboardingScreen(
    container: AppContainer,
    onConnected: () -> Unit,
    viewModel: OnboardingViewModel = viewModel(
        factory = OnboardingViewModelFactory(container),
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isFinished) {
        if (uiState.isFinished) {
            onConnected()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayMedium,
            color = SoundnavPurpleLight,
        )
        Spacer(modifier = Modifier.height(24.dp))

        when (uiState.step) {
            OnboardingStep.Welcome -> WelcomeStep(
                musicConnected = uiState.musicConnected,
                absConnected = uiState.absConnected,
                onSetupMusic = viewModel::openMusicStep,
                onSetupAudiobooks = viewModel::openAudiobooksStep,
                onSkipAll = viewModel::skipAll,
                onFinish = viewModel::finishOnboarding,
            )
            OnboardingStep.Music -> MusicStep(
                uiState = uiState,
                onServerNameChange = viewModel::updateServerName,
                onInternalUrlChange = viewModel::updateInternalUrl,
                onExternalUrlChange = viewModel::updateExternalUrl,
                onUsernameChange = viewModel::updateUsername,
                onPasswordChange = viewModel::updatePassword,
                onConnect = viewModel::connectMusic,
                onSkip = viewModel::skipMusicStep,
                onContinue = viewModel::continueFromMusic,
                onBack = viewModel::backToWelcome,
            )
            OnboardingStep.Audiobooks -> AudiobooksStep(
                uiState = uiState,
                onServerNameChange = viewModel::updateAbsServerName,
                onInternalUrlChange = viewModel::updateAbsInternalUrl,
                onExternalUrlChange = viewModel::updateAbsExternalUrl,
                onUsernameChange = viewModel::updateAbsUsername,
                onPasswordChange = viewModel::updateAbsPassword,
                onConnect = viewModel::connectAudiobooks,
                onSkip = viewModel::skipAudiobooksStep,
                onFinish = viewModel::finishOnboarding,
                onBack = viewModel::backToWelcome,
            )
        }
    }
}

@Composable
private fun WelcomeStep(
    musicConnected: Boolean,
    absConnected: Boolean,
    onSetupMusic: () -> Unit,
    onSetupAudiobooks: () -> Unit,
    onSkipAll: () -> Unit,
    onFinish: () -> Unit,
) {
    Text(
        text = stringResource(R.string.onboarding_welcome_title),
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.onboarding_welcome_subtitle),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    if (musicConnected || absConnected) {
        Spacer(modifier = Modifier.height(12.dp))
        if (musicConnected) {
            Text(
                text = stringResource(R.string.onboarding_music_connected),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (absConnected) {
            Text(
                text = stringResource(R.string.onboarding_abs_connected),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
    Spacer(modifier = Modifier.height(32.dp))
    Button(onClick = onSetupMusic, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.onboarding_setup_music))
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(onClick = onSetupAudiobooks, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.onboarding_setup_audiobooks))
    }
    Spacer(modifier = Modifier.height(8.dp))
    if (musicConnected || absConnected) {
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.onboarding_finish))
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
    TextButton(onClick = onSkipAll, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.onboarding_skip_all))
    }
}

@Composable
private fun MusicStep(
    uiState: OnboardingUiState,
    onServerNameChange: (String) -> Unit,
    onInternalUrlChange: (String) -> Unit,
    onExternalUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConnect: () -> Unit,
    onSkip: () -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_music_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.onboarding_music_subtitle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_music_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (uiState.musicConnected) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_music_connected),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        ServerFields(
            serverName = uiState.serverName,
            internalUrl = uiState.internalUrl,
            externalUrl = uiState.externalUrl,
            username = uiState.username,
            password = uiState.password,
            onServerNameChange = onServerNameChange,
            onInternalUrlChange = onInternalUrlChange,
            onExternalUrlChange = onExternalUrlChange,
            onUsernameChange = onUsernameChange,
            onPasswordChange = onPasswordChange,
            enabled = !uiState.isLoading,
        )
        ErrorText(uiState.errorMessage)
        Spacer(modifier = Modifier.height(16.dp))
        if (uiState.isLoading) {
            CircularProgressIndicator(color = SoundnavPurpleLight)
        } else {
            if (!uiState.musicConnected) {
                Button(onClick = onConnect, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.onboarding_connect))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_continue))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_skip_step))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_back))
            }
        }
    }
}

@Composable
private fun AudiobooksStep(
    uiState: OnboardingUiState,
    onServerNameChange: (String) -> Unit,
    onInternalUrlChange: (String) -> Unit,
    onExternalUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConnect: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.onboarding_abs_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.onboarding_abs_subtitle),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_abs_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (uiState.absConnected) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.onboarding_abs_connected),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        ServerFields(
            serverName = uiState.absServerName,
            internalUrl = uiState.absInternalUrl,
            externalUrl = uiState.absExternalUrl,
            username = uiState.absUsername,
            password = uiState.absPassword,
            onServerNameChange = onServerNameChange,
            onInternalUrlChange = onInternalUrlChange,
            onExternalUrlChange = onExternalUrlChange,
            onUsernameChange = onUsernameChange,
            onPasswordChange = onPasswordChange,
            enabled = !uiState.isLoading,
        )
        ErrorText(uiState.errorMessage)
        Spacer(modifier = Modifier.height(16.dp))
        if (uiState.isLoading) {
            CircularProgressIndicator(color = SoundnavPurpleLight)
        } else {
            if (!uiState.absConnected) {
                Button(onClick = onConnect, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.onboarding_connect))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_finish))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_skip_step))
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_back))
            }
        }
    }
}

@Composable
private fun ServerFields(
    serverName: String,
    internalUrl: String,
    externalUrl: String,
    username: String,
    password: String,
    onServerNameChange: (String) -> Unit,
    onInternalUrlChange: (String) -> Unit,
    onExternalUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    enabled: Boolean,
) {
    OutlinedTextField(
        value = serverName,
        onValueChange = onServerNameChange,
        label = { Text(stringResource(R.string.settings_server_name)) },
        placeholder = { Text(stringResource(R.string.settings_server)) },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedTextField(
        value = internalUrl,
        onValueChange = onInternalUrlChange,
        label = { Text(stringResource(R.string.settings_server_url_internal)) },
        placeholder = { Text("http://192.168.1.10:4533") },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedTextField(
        value = externalUrl,
        onValueChange = onExternalUrlChange,
        label = { Text(stringResource(R.string.settings_server_url_external)) },
        placeholder = { Text("https://music.example.com") },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedTextField(
        value = username,
        onValueChange = onUsernameChange,
        label = { Text(stringResource(R.string.settings_server_username)) },
        singleLine = true,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(12.dp))
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(stringResource(R.string.settings_server_password)) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ErrorText(message: String?) {
    message?.let { error ->
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = error, color = MaterialTheme.colorScheme.error)
    }
}
