package com.funnylanguage.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.funnylanguage.app.data.settings.Bookmark
import com.funnylanguage.app.data.settings.Music
import com.funnylanguage.app.data.settings.MusicRepository
import com.funnylanguage.app.data.settings.Track
import com.funnylanguage.app.domain.MusicRules
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MusicTest {
    @get:Rule val folder = TemporaryFolder()

    private fun play(visible: Boolean, counting: Boolean, playing: Boolean) =
        MusicRules.shouldPlay(true, true, visible, counting, playing)

    @Test
    fun keepsPlayingInTheBackgroundOnlyWhileTheTimerCounts() {
        assertTrue(play(visible = true, counting = false, playing = false))
        assertTrue(play(visible = true, counting = true, playing = true))
        assertTrue(play(visible = false, counting = true, playing = true))
        // Rời app khi không đếm giờ, hoặc tạm dừng đồng hồ lúc ở nền: dừng.
        assertFalse(play(visible = false, counting = false, playing = true))
        // Không tự bật nhạc từ nền.
        assertFalse(play(visible = false, counting = true, playing = false))
    }

    @Test
    fun silentWhenOffOrWithoutTracks() {
        assertFalse(MusicRules.shouldPlay(false, true, true, true, true))
        assertFalse(MusicRules.shouldPlay(true, false, true, true, true))
    }

    @Test
    fun remembersTracksAndTurnsOnWithTheFirstOne() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "music.preferences_pb")
        }
        val repo = MusicRepository(store)
        assertEquals(Music(), repo.music.first())

        val first = Track("content://a", "Suối.mp3")
        val second = Track("content://b", "Mưa.mp3")
        repo.add(listOf(first))
        assertTrue(repo.music.first().enabled)

        repo.setEnabled(false)
        repo.add(listOf(first, second))
        assertEquals(listOf(first, second), repo.music.first().tracks)
        // Đã tắt thì thêm bài không tự bật lại.
        assertFalse(repo.music.first().enabled)

        assertNull(repo.bookmark())
        val before = repo.music.first()
        repo.saveBookmark(Bookmark(second.uri, 90_000))
        assertEquals(Bookmark(second.uri, 90_000), repo.bookmark())
        assertEquals(before, repo.music.first())

        repo.remove(first.uri)
        repo.setVolume(150)
        assertEquals(listOf(second), repo.music.first().tracks)
        assertEquals(100, repo.music.first().volume)
    }
}
