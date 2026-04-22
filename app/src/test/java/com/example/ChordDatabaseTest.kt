package com.example

import com.example.guitarmate.chords.ChordDatabase
import org.junit.Test

class ChordDatabaseTest {
    @Test
    fun testCMajorVoicings() {
        val voicings = ChordDatabase.getChordVoicingsFormatted("C")
        println("C Major Chord Voicings:")
        voicings.forEachIndexed { index, voicing ->
            println("  ${index + 1}. $voicing")
        }
        println("Total voicings: ${voicings.size}")
    }

    @Test
    fun testChordNotesAndOffsets() {
        println("\nC Major Chord:")
        println("  Offsets: ${ChordDatabase.majorChordOffsets("C")}")
    }
}