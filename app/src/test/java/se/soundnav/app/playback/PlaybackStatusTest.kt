package se.soundnav.app.playback

import androidx.media3.common.PlaybackException
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Test
import se.soundnav.app.data.audiobookshelf.AudiobookshelfException
import se.soundnav.app.ui.player.PlaybackFailure
import se.soundnav.app.ui.player.classifyPlaybackFailure
import se.soundnav.app.ui.player.requestFailure

class PlaybackStatusTest {
    @Test fun authenticationErrorsExplainSignInInsteadOfNetworkFailure() {
        assertEquals(PlaybackFailure.Authorization,
            classifyPlaybackFailure(PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS, 401))
        assertEquals(PlaybackFailure.Authorization, requestFailure(AudiobookshelfException("hidden", 403)))
    }
    @Test fun connectionTimeoutOffersNetworkRecovery() {
        assertEquals(PlaybackFailure.Network,
            classifyPlaybackFailure(PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT))
        assertEquals(PlaybackFailure.Network, requestFailure(IOException("private-server-url")))
    }
    @Test fun unsupportedFormatIsDifferentFromUnknownFailure() {
        assertEquals(PlaybackFailure.Unsupported,
            classifyPlaybackFailure(PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED))
        assertEquals(PlaybackFailure.Generic, requestFailure(IllegalArgumentException("not exposed")))
    }
}
