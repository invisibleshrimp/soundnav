package se.soundnav.app.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import se.soundnav.app.AppContainer

class LibraryViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LibraryViewModel::class.java)) {
            return LibraryViewModel(
                container.repository,
                container.offlineLibrary,
                container.musicPreferenceStore,
                container.applicationContext,
                container.playlistOverlayStore,
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
