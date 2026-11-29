package com.funnylanguage.app.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Dịp phát tiếng: chạm, trả lời đúng, trả lời sai, hoàn thành. */
enum class Cue { TAP, CORRECT, WRONG, DONE }

/** Giọng của từng loài. */
enum class Voice { KOTORI, MEJIRO, ROBIN, OWL }

/**
 * Tiếng chim tổng hợp bằng phép tính, không dùng file âm thanh. Mỗi tiếng gồm vài nốt trượt cao độ.
 */
object BirdSong {
    const val SAMPLE_RATE = 22_050

    /** Một nốt: bắt đầu ở [startMs], trượt từ [fromHz] đến [toHz]; [trillHz] khác 0 thì rung. */
    private data class Note(
        val startMs: Int,
        val lengthMs: Int,
        val fromHz: Double,
        val toHz: Double,
        val volume: Double = 1.0,
        val trillHz: Double = 0.0,
    )

    private fun notes(cue: Cue, voice: Voice): List<Note> = if (voice == Voice.OWL) owl(cue) else {
        // Cao độ gốc của loài; vành khuyên cao và líu lo, cổ đỏ trầm hơn và luyến.
        val base = when (voice) {
            Voice.MEJIRO -> 3600.0
            Voice.ROBIN -> 2500.0
            else -> 3000.0
        }
        val trill = when (voice) {
            Voice.MEJIRO -> 38.0
            Voice.ROBIN -> 18.0
            else -> 0.0
        }
        when (cue) {
            Cue.TAP -> listOf(
                Note(0, 70, base, base * 1.3, 0.7, trill),
                Note(95, 60, base * 1.15, base * 1.4, 0.55, trill),
            )
            Cue.CORRECT -> listOf(
                Note(0, 80, base * 0.9, base * 1.15, 0.8),
                Note(100, 80, base * 1.1, base * 1.35, 0.85),
                Note(200, 150, base * 1.35, base * 1.6, 0.9, trill),
            )
            // Nhẹ và đi xuống, không chê trách.
            Cue.WRONG -> listOf(
                Note(0, 130, base * 0.75, base * 0.62, 0.45),
                Note(170, 170, base * 0.62, base * 0.5, 0.35),
            )
            Cue.DONE -> listOf(
                Note(0, 90, base, base * 1.25, 0.8, trill),
                Note(120, 90, base * 1.2, base, 0.7),
                Note(240, 90, base * 1.1, base * 1.45, 0.8, trill),
                Note(370, 70, base * 1.45, base * 1.3, 0.65),
                Note(460, 240, base * 1.2, base * 1.65, 0.9, trill.coerceAtLeast(24.0)),
            )
        }
    }

    /** Cú kêu "hu hu" trầm. */
    private fun owl(cue: Cue): List<Note> = when (cue) {
        Cue.TAP, Cue.CORRECT -> listOf(
            Note(0, 160, 520.0, 480.0, 0.7),
            Note(230, 260, 500.0, 430.0, 0.8, 7.0),
        )
        Cue.WRONG -> listOf(Note(0, 300, 420.0, 330.0, 0.6))
        Cue.DONE -> listOf(
            Note(0, 160, 520.0, 480.0, 0.7),
            Note(220, 160, 560.0, 520.0, 0.8),
            Note(440, 300, 600.0, 470.0, 0.85, 8.0),
        )
    }

    /** Mẫu âm 16 bit một kênh ở [SAMPLE_RATE]. */
    fun samples(cue: Cue, voice: Voice): ShortArray {
        val notes = notes(cue, voice)
        fun count(ms: Int) = ms * SAMPLE_RATE / 1000
        val out = DoubleArray(count(notes.maxOf { it.startMs + it.lengthMs }))
        notes.forEach { note ->
            val length = count(note.lengthMs)
            val offset = count(note.startMs)
            var phase = 0.0
            for (i in 0 until length) {
                val t = i.toDouble() / length
                val seconds = i.toDouble() / SAMPLE_RATE
                val glide = note.fromHz + (note.toHz - note.fromHz) * t
                val wobble = if (note.trillHz == 0.0) 0.0 else sin(2 * PI * note.trillHz * seconds) * 0.06
                phase += 2 * PI * glide * (1 + wobble) / SAMPLE_RATE
                // Vào và tắt êm để không nghe tiếng "tách".
                val envelope = min(1.0, min(t / 0.15, (1 - t) / 0.35))
                // Thêm chút hoạ âm cho đỡ giống tiếng bíp.
                out[offset + i] += (sin(phase) + 0.18 * sin(2 * phase)) / 1.18 * envelope * note.volume
            }
        }
        return ShortArray(out.size) { (out[it].coerceIn(-1.0, 1.0) * PEAK).roundToInt().toShort() }
    }

    /**
     * Tiếng chạm vào bụi lá: nhiều hạt tiếng ồn cao, ngắn, chồng lên nhau, nhỏ hơn tiếng chim nhiều.
     */
    fun rustle(): ShortArray {
        // Hạt giống cố định để lần nào cũng ra cùng một tiếng.
        val random = Random(7)
        val out = DoubleArray(SAMPLE_RATE * RUSTLE_MILLIS / 1000)
        repeat(GRAINS) { grain ->
            val length = SAMPLE_RATE * random.nextInt(12, 36) / 1000
            val start = (out.size - length) * grain / GRAINS
            val volume = 0.35 + random.nextDouble() * 0.65
            var previous = 0.0
            var smooth = 0.0
            for (i in 0 until length) {
                val noise = random.nextDouble() * 2 - 1
                // Bỏ phần trầm rồi làm mềm phần quá chói.
                smooth += 0.55 * ((noise - previous) / 2 - smooth)
                previous = noise
                val t = i.toDouble() / length
                out[start + i] += smooth * min(1.0, min(t / 0.2, (1 - t) / 0.6)) * volume
            }
        }
        val loudest = out.maxOf { abs(it) }
        return ShortArray(out.size) { (out[it] / loudest * RUSTLE_PEAK).roundToInt().toShort() }
    }

    private const val RUSTLE_MILLIS = 220
    private const val GRAINS = 14
    private const val RUSTLE_PEAK = 0.1 * Short.MAX_VALUE

    /** Để dành khoảng trống, âm lượng thật do người dùng chỉnh. */
    private const val PEAK = 0.32 * Short.MAX_VALUE
}
