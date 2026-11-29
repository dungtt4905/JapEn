package com.funnylanguage.app.domain

import kotlin.math.abs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BirdSongTest {
    private val all = Cue.entries.flatMap { cue -> Voice.entries.map { cue to it } }

    @Test
    fun everyCallIsShortAudibleAndQuiet() {
        all.forEach { (cue, voice) ->
            val samples = BirdSong.samples(cue, voice)
            val millis = samples.size * 1000 / BirdSong.SAMPLE_RATE
            assertTrue("$cue $voice dài $millis ms", millis in 100..800)
            val loudest = samples.maxOf { abs(it.toInt()) }
            assertTrue("$cue $voice to $loudest", loudest in 1_000..Short.MAX_VALUE / 3 + 1)
        }
    }

    @Test
    fun startsAndEndsSoftlyToAvoidClicks() {
        all.forEach { (cue, voice) ->
            val samples = BirdSong.samples(cue, voice)
            assertTrue("$cue $voice", abs(samples.first().toInt()) < 200)
            assertTrue("$cue $voice", abs(samples.last().toInt()) < 200)
        }
    }

    @Test
    fun leafRustleIsShortAndMuchQuieterThanBirds() {
        val rustle = BirdSong.rustle()
        assertTrue(rustle.size * 1000 / BirdSong.SAMPLE_RATE in 100..300)
        val loudest = rustle.maxOf { abs(it.toInt()) }
        assertTrue("to $loudest", loudest in 1_000..Short.MAX_VALUE / 9)
        assertTrue(abs(rustle.first().toInt()) < 200 && abs(rustle.last().toInt()) < 200)
    }

    @Test
    fun rightAndWrongSoundDifferent() {
        Voice.entries.forEach {
            assertFalse(BirdSong.samples(Cue.CORRECT, it).contentEquals(BirdSong.samples(Cue.WRONG, it)))
        }
    }
}
