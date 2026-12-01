package com.funnylanguage.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.funnylanguage.app.data.settings.Settings
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.CustomAmount
import com.funnylanguage.app.domain.JlptLevel
import com.funnylanguage.app.domain.StudyLevel
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun defaultsAreBusyWithFuriganaAndAreasAreIndependent() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "settings.preferences_pb")
        }
        val repo = SettingsRepository(store)
        assertEquals(Settings(), repo.settings.first())
        assertEquals(StudyLevel.BUSY, repo.settings.first().area(Area.JA).level)
        assertEquals(StudyLevel.BUSY, repo.settings.first().area(Area.EN).level)

        repo.setLevel(Area.JA, StudyLevel.CUSTOM)
        repo.setCustom(Area.JA, CustomAmount(newWords = 8))
        repo.setShowFurigana(false)

        val settings = repo.settings.first()
        assertEquals(StudyLevel.CUSTOM, settings.japanese.level)
        assertEquals(8, settings.japanese.custom.newWords)
        assertEquals(StudyLevel.BUSY, settings.english.level)
        assertEquals(false, settings.showFurigana)
    }

    @Test
    fun christmasKeepsTheLightDarkChoiceUntilOneIsPickedAgain() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "theme.preferences_pb")
        }
        val repo = SettingsRepository(store)
        repo.setDarkMode(false)
        repo.setChristmas(true)
        assertEquals(true, repo.settings.first().christmas)
        assertEquals(false, repo.settings.first().darkMode)

        repo.setDarkMode(true)
        assertEquals(false, repo.settings.first().christmas)

        repo.restore(Settings(christmas = true))
        assertEquals(true, repo.settings.first().christmas)
        repo.restore(Settings())
        assertEquals(false, repo.settings.first().christmas)
    }

    @Test
    fun japaneseLevelIsUnsetAtFirstAndSurvivesOldBackups() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "level.preferences_pb")
        }
        val repo = SettingsRepository(store)
        assertEquals(null, repo.settings.first().jaLevel)
        assertEquals(JlptLevel.N2, repo.settings.first().studyLevel)

        repo.setJaLevel(JlptLevel.N1)
        repo.restore(Settings())
        assertEquals(JlptLevel.N1, repo.settings.first().jaLevel)
        repo.restore(Settings(jaLevel = JlptLevel.N2))
        assertEquals(JlptLevel.N2, repo.settings.first().jaLevel)
    }
}
