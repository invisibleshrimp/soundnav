package se.soundnav.app.ui.player

import org.junit.Assert.*
import org.junit.Test

class TimelineSeekPreviewTest {
    @Test fun previewKeepsSelectedTimeIndependentOfOngoingPlaybackUntilRelease() {
        val preview = TimelineSeekPreview.at("abs:book:file", 3_600_000L, 0.75f)!!
        assertEquals(2_700_000L, preview.positionMs)
        assertEquals(2_700_000L, preview.release("abs:book:file", 3_600_000L))
    }
    @Test fun changingTrackOrDurationInvalidatesPendingRelease() {
        val preview = TimelineSeekPreview.at("abs:book:file", 3_600_000L, 0.75f)!!
        assertNull(preview.release("abs:other:file", 3_600_000L))
        assertNull(preview.release("abs:book:file", 1_800_000L))
    }
    @Test fun unavailableMetadataNeverCreatesPreview() {
        assertNull(TimelineSeekPreview.at(null, 60_000L, 0.5f))
        assertNull(TimelineSeekPreview.at("track", 0L, 0.5f))
        assertNull(TimelineSeekPreview.at("track", 60_000L, Float.NaN))
    }
}
