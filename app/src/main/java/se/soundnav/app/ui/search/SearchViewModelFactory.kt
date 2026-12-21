package se.soundnav.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import se.soundnav.app.AppContainer

class SearchViewModelFactory(
    private val container: AppContainer,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SearchViewModel::class.java)) {
            return SearchViewModel(
                repository = container.repository,
                audiobookshelfRepository = container.audiobookshelfRepository,
                audiobookSearchIndex = container.audiobookSearchIndex,
                musicPreferenceStore = container.musicPreferenceStore,
                musicExclusions = container.musicExclusionStore::current,
                searchHistoryStore = container.searchHistoryStore,
                credentialsStore = container.credentialsStore,
                appContext = container.applicationContext,
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
