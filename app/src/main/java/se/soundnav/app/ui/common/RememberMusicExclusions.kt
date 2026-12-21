package se.soundnav.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import se.soundnav.app.AppContainer
import se.soundnav.app.data.local.MusicExclusions

@Composable
internal fun rememberMusicExclusions(container: AppContainer): MusicExclusions {
    val store = container.musicExclusionStore
    val revision by store.revision.collectAsStateWithLifecycle()
    return remember(container.homePlaylistScope(), revision) { store.current() }
}
