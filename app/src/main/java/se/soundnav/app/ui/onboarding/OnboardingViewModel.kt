package se.soundnav.app.ui.onboarding

import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import se.soundnav.app.AppContainer
import se.soundnav.app.R
import se.soundnav.app.data.network.SubsonicApiException
import se.soundnav.app.data.network.resolvePrimaryServerUrl
import se.soundnav.app.ui.common.userFacingError

enum class OnboardingStep {
    Welcome,
    Music,
    Audiobooks,
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val serverName: String = "",
    val internalUrl: String = "",
    val externalUrl: String = "",
    val username: String = "",
    val password: String = "",
    val absServerName: String = "",
    val absInternalUrl: String = "",
    val absExternalUrl: String = "",
    val absUsername: String = "",
    val absPassword: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val musicConnected: Boolean = false,
    val absConnected: Boolean = false,
    val isFinished: Boolean = false,
)

class OnboardingViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val credentialsStore = container.credentialsStore
    private val absCredentialsStore = container.audiobookshelfCredentialsStore
    private val repository = container.repository
    private val absRepository = container.audiobookshelfRepository
    private val musicPrefs = container.musicPreferenceStore
    private val audiobooksPrefs = container.audiobooksPreferenceStore
    private val appContext = container.applicationContext

    private val _uiState = MutableStateFlow(
        OnboardingUiState(
            musicConnected = credentialsStore.hasCredentials(),
            absConnected = absRepository.hasConfiguredBackend(),
        ),
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun openMusicStep() {
        val creds = credentialsStore.getCredentials()
        _uiState.update {
            it.copy(
                step = OnboardingStep.Music,
                errorMessage = null,
                serverName = creds?.serverName.orEmpty(),
                internalUrl = creds?.internalUrl.orEmpty().ifBlank {
                    if (creds?.externalUrl.isNullOrBlank()) creds?.serverUrl.orEmpty() else ""
                },
                externalUrl = creds?.externalUrl.orEmpty(),
                username = creds?.username.orEmpty(),
            )
        }
    }

    fun openAudiobooksStep() {
        val creds = absCredentialsStore.getCredentials()
        _uiState.update {
            it.copy(
                step = OnboardingStep.Audiobooks,
                errorMessage = null,
                absServerName = creds?.serverName.orEmpty(),
                absInternalUrl = creds?.internalUrl.orEmpty().ifBlank {
                    if (creds?.externalUrl.isNullOrBlank()) creds?.serverUrl.orEmpty() else ""
                },
                absExternalUrl = creds?.externalUrl.orEmpty(),
                absUsername = creds?.username.orEmpty(),
            )
        }
    }

    fun backToWelcome() {
        _uiState.update { it.copy(step = OnboardingStep.Welcome, errorMessage = null) }
    }

    fun updateServerName(value: String) {
        _uiState.update { it.copy(serverName = value, errorMessage = null) }
    }

    fun updateInternalUrl(value: String) {
        _uiState.update { it.copy(internalUrl = value, errorMessage = null) }
    }

    fun updateExternalUrl(value: String) {
        _uiState.update { it.copy(externalUrl = value, errorMessage = null) }
    }

    fun updateUsername(value: String) {
        _uiState.update { it.copy(username = value, errorMessage = null) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun updateAbsServerName(value: String) {
        _uiState.update { it.copy(absServerName = value, errorMessage = null) }
    }

    fun updateAbsInternalUrl(value: String) {
        _uiState.update { it.copy(absInternalUrl = value, errorMessage = null) }
    }

    fun updateAbsExternalUrl(value: String) {
        _uiState.update { it.copy(absExternalUrl = value, errorMessage = null) }
    }

    fun updateAbsUsername(value: String) {
        _uiState.update { it.copy(absUsername = value, errorMessage = null) }
    }

    fun updateAbsPassword(value: String) {
        _uiState.update { it.copy(absPassword = value, errorMessage = null) }
    }

    fun connectMusic() {
        val state = _uiState.value
        if (state.username.isBlank() || state.password.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = appContext.getString(R.string.settings_server_required))
            }
            return
        }
        val primaryUrl = resolvePrimaryServerUrl(state.internalUrl, state.externalUrl)
        if (primaryUrl == null) {
            _uiState.update {
                it.copy(errorMessage = appContext.getString(R.string.settings_server_url_required))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                withContext(Dispatchers.IO) {
                    repository.ping(primaryUrl, state.username, state.password)
                    credentialsStore.saveCredentials(
                        serverUrl = primaryUrl,
                        username = state.username,
                        password = state.password,
                        serverName = state.serverName.ifBlank { null },
                        internalUrl = state.internalUrl.ifBlank { null },
                        externalUrl = state.externalUrl.ifBlank { null },
                    )
                    repository.invalidateCache()
                }
                if (!musicPrefs.isTabEnabled()) {
                    musicPrefs.setTabEnabled(true)
                }
                Toast.makeText(
                    appContext,
                    appContext.getString(R.string.onboarding_music_connected),
                    Toast.LENGTH_SHORT,
                ).show()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        musicConnected = true,
                        step = OnboardingStep.Audiobooks,
                        errorMessage = null,
                    )
                }
            } catch (e: SubsonicApiException) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.settings_server_failed),
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.settings_server_failed),
                    )
                }
            }
        }
    }

    fun connectAudiobooks() {
        val state = _uiState.value
        if (state.absUsername.isBlank() || state.absPassword.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = appContext.getString(R.string.settings_server_required))
            }
            return
        }
        val primaryUrl = resolvePrimaryServerUrl(state.absInternalUrl, state.absExternalUrl)
        if (primaryUrl == null) {
            _uiState.update {
                it.copy(errorMessage = appContext.getString(R.string.settings_server_url_required))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                withContext(Dispatchers.IO) {
                    absRepository.loginAndSave(
                        primaryUrl,
                        state.absUsername,
                        state.absPassword,
                    )
                    val saved = absCredentialsStore.getCredentials()
                    if (saved != null) {
                        absCredentialsStore.saveCredentials(
                            serverUrl = saved.serverUrl,
                            username = saved.username,
                            password = saved.password,
                            token = saved.token,
                            libraryId = saved.libraryId,
                            serverName = state.absServerName.ifBlank { null },
                            internalUrl = state.absInternalUrl.ifBlank { null },
                            externalUrl = state.absExternalUrl.ifBlank { null },
                        )
                    }
                }
                if (!audiobooksPrefs.isTabEnabled()) {
                    audiobooksPrefs.setTabEnabled(true)
                }
                Toast.makeText(
                    appContext,
                    appContext.getString(R.string.onboarding_abs_connected),
                    Toast.LENGTH_SHORT,
                ).show()
                _uiState.update {
                    it.copy(isLoading = false, absConnected = true, errorMessage = null)
                }
                finishOnboarding()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.userFacingError(R.string.settings_server_failed),
                    )
                }
            }
        }
    }

    fun skipMusicStep() {
        _uiState.update { it.copy(step = OnboardingStep.Audiobooks, errorMessage = null) }
    }

    fun skipAudiobooksStep() {
        finishOnboarding()
    }

    fun skipAll() {
        finishOnboarding()
    }

    fun continueFromMusic() {
        _uiState.update { it.copy(step = OnboardingStep.Audiobooks, errorMessage = null) }
    }

    fun finishOnboarding() {
        credentialsStore.markOnboardingCompleted()
        _uiState.update { it.copy(isFinished = true) }
    }
}
