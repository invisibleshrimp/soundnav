package se.soundnav.app.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import android.content.Context
import se.soundnav.app.data.local.AudiobookSeekUndoStore

class SoundnavPlaybackViewModelFactory(
    private val context: Context,
    private val seekUndoStore: AudiobookSeekUndoStore,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SoundnavPlaybackViewModel::class.java)) {
            return SoundnavPlaybackViewModel(context, seekUndoStore) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
