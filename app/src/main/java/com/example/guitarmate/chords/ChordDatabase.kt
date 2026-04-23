package com.example.guitarmate.chords

import com.example.guitarmate.chords.ChordDatabase.standardTuning
import com.example.guitarmate.chords.ChordVoicings.findMajorChordVoicings
import com.example.guitarmate.chords.ChordVoicings.findMajorSeventhChordVoicings
import com.example.guitarmate.chords.ChordVoicings.findMinorChordVoicings
import com.example.guitarmate.chords.ChordVoicings.findMinorSeventhChordVoicings

typealias Note = String
typealias ChordVoicing = List<Int>




object ChordVoicings {
    fun noteOffset(note: String): Int {
        val normalized = note.uppercase().trim()

        return when (normalized) {
            "C" -> 0
            "C#", "DB" -> 1
            "D" -> 2
            "D#", "EB" -> 3
            "E" -> 4
            "F" -> 5
            "F#", "GB" -> 6
            "G" -> 7
            "G#", "AB" -> 8
            "A" -> 9
            "A#", "BB" -> 10
            "B" -> 11
            else -> throw IllegalArgumentException("Invalid note: $note")
        }
    }

    fun majorChordOffsets(rootNote: String): List<Int> {
        val rootOffset = noteOffset(rootNote)
        return listOf(
            rootOffset,
            (rootOffset + 4) % 12,  // major third
            (rootOffset + 7) % 12   // perfect fifth
        )
    }

    fun minorChordOffsets(rootNote: String): List<Int> {
        val rootOffset = noteOffset(rootNote)
        return listOf(
            rootOffset,
            (rootOffset + 3) % 12,  // minor third
            (rootOffset + 7) % 12   // perfect fifth
        )
    }

    fun majorSeventhChordOffsets(rootNote: String): List<Int> {
        val rootOffset = noteOffset(rootNote)
        return listOf(
            rootOffset,
            (rootOffset + 4) % 12,  // major third
            (rootOffset + 7) % 12,  // perfect fifth
            (rootOffset + 10) % 12  // minor seventh
        )
    }

    fun minorSeventhChordOffsets(rootNote: String): List<Int> {
        val rootOffset = noteOffset(rootNote)
        return listOf(
            rootOffset,
            (rootOffset + 3) % 12,  // minor third
            (rootOffset + 7) % 12,  // perfect fifth
            (rootOffset + 10) % 12  // minor seventh
        )
    }

    fun validFretsForString(stringOffset: Int, chordOffsets: List<Int>, maxFrets: Int = 12): List<Int> {
        val validFrets = mutableListOf<Int>()
        for (fret in 0..maxFrets) {
            val noteOffset = (stringOffset + fret) % 12
            if (noteOffset in chordOffsets) {
                validFrets.add(fret)
            }
        }
        return validFrets
    }



    fun findChordVoicings(
        chordOffsets: List<Int>,
        baseNote: Note,
        maxFrets: Int = 12
    ): List<ChordVoicing> {
        return findChordVoicings(
            chordOffsets,
            mutableListOf(noteOffset(baseNote)),
            maxFrets
        )
    }

    fun findChordVoicings(
        chordOffsets: List<Int>,
        acceptableBaseNotes: List<Int>,
        maxFrets: Int = 12
    ): List<ChordVoicing> {

        val validVoicings = mutableListOf<List<Int>>()

        // Try all continuous subsets of size 6, 5, 4
        for (size in listOf(6, 5, 4)) {
            for (startString in 0..(6 - size)) {
                val endString = startString + size

                // Get valid frets for each string in this subset
                val subsetValidFrets = (startString until endString).map { stringIndex ->
                    validFretsForString(standardTuning[stringIndex], chordOffsets, maxFrets)
                }

                // Generate all combinations of frets for this subset
                val combinations = generateFretCombinations(subsetValidFrets)

                for (fretCombination in combinations) {
                    // Create full fret list (-1 for unplayed strings)
                    val fullFrets = MutableList(6) { -1 }
                    for (i in 0 until size) {
                        fullFrets[startString + i] = fretCombination[i]
                    }

                    // Validate
                    if (isValidVoicing(fullFrets, chordOffsets, acceptableBaseNotes, standardTuning)) {
                        validVoicings.add(fullFrets.toList())
                    }
                }
            }
        }

        return filterRedundantVoicings(validVoicings).sortedBy { it.filter { offset -> offset != -1}.min() }
    }

    fun findMajorChordVoicings(chordRoot: Note, startNote: Note, maxFrets: Int = 12): List<ChordVoicing> {
        return findChordVoicings(
            majorChordOffsets(chordRoot),
            startNote,
            maxFrets
        )
    }

    fun findMinorChordVoicings(chordRoot: String, startNote: Note, maxFrets: Int = 12): List<ChordVoicing> {
        return findChordVoicings(
            minorChordOffsets(chordRoot),
            startNote,
            maxFrets
        )
    }

    fun findMajorSeventhChordVoicings(chordRoot: Note, startNote: Note, maxFrets: Int = 12): List<ChordVoicing> {
        return findChordVoicings(
            majorSeventhChordOffsets(chordRoot),
            startNote,
            maxFrets
        )
    }

    fun findMinorSeventhChordVoicings(chordRoot: Note, startNote: Note, maxFrets: Int = 12): List<ChordVoicing> {
        return findChordVoicings(
            minorSeventhChordOffsets(chordRoot),
            startNote,
            maxFrets
        )
    }

    private fun isValidVoicing(
        frets: List<Int>,
        chordOffsets: List<Int>,
        acceptableBaseNotes: List<Int>,
        tuning: List<Int>
    ): Boolean {
        val playedIndices = frets.indices.filter { frets[it] != -1 }

        if (playedIndices.isEmpty()) return false

        // a) Base note is one of the acceptable notes
        val lowestPlayedIndex = playedIndices.first()
        val lowestNote = (tuning[lowestPlayedIndex] + frets[lowestPlayedIndex]) % 12
        if (lowestNote !in acceptableBaseNotes) return false

        // b) All notes from chord are present
        val playedNotes = playedIndices.map { i ->
            (tuning[i] + frets[i]) % 12
        }.toSet()

        if (!chordOffsets.all { it in playedNotes }) return false

        // c) Maximum distance between frets is 3
        val fretValues = playedIndices.map { frets[it] }
        if (fretValues.maxOrNull()!! - fretValues.minOrNull()!! > 3) return false

        // d) Either 4 or fewer non-open strings, or barre chord
        val nonOpenCount = fretValues.count { it != 0 }

        if (nonOpenCount <= 4) {
            return true
        } else {
            val minFret = fretValues.minOrNull()!!
            val countGreater = fretValues.count { it > minFret }
            return countGreater <= 3
        }
    }

    private fun voicingIsSubset(voicingSubset: List<Int>, voicingSuperset: List<Int>) : Boolean {
        // Subset must match superset in all of its notes
        return voicingSubset.zip(voicingSuperset).all { (a, b) -> a == -1 || a == b} && voicingSubset != voicingSuperset
    }

    private fun filterRedundantVoicings(voicings: List<List<Int>>): List<List<Int>> {
        return voicings.filter { filterVoicing -> !voicings.any {voicingIsSubset(filterVoicing, it)} }
    }



    private fun generateFretCombinations(listOfLists: List<List<Int>>): List<List<Int>> {
        if (listOfLists.isEmpty()) return listOf(emptyList())

        val result = mutableListOf<List<Int>>()
        val firstList = listOfLists[0]
        val restCombinations = generateFretCombinations(listOfLists.drop(1))

        for (item in firstList) {
            for (rest in restCombinations) {
                result.add(listOf(item) + rest)
            }
        }

        return result
    }
}










object ChordDatabase {
    val majorChordVoicings : MutableMap<String, List<ChordVoicing>> = mutableMapOf()
    val minorChordVoicings : MutableMap<String, List<ChordVoicing>> = mutableMapOf()
    val majorSeventhChordVoicings: MutableMap<String, List<ChordVoicing>> = mutableMapOf()
    val minorSeventhChordVoicings: MutableMap<String, List<ChordVoicing>> = mutableMapOf()

    val chordDatabase: MutableMap<ChordVoicing, String> = mutableMapOf()
    private val noteNames = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    val standardTuning = listOf(4, 9, 2, 7, 11, 4)  // Low E, A, D, G, B, High E

    init {
        noteNames.forEach { note ->
            val major = findMajorChordVoicings(note, note)
            major.forEach { chordDatabase[it] = note }
            majorChordVoicings[note] = major

            val minor = findMinorChordVoicings(note, note)
            minor.forEach { chordDatabase[it] = note + "m" }
            minorChordVoicings[note] = minor

            val major7 = findMajorSeventhChordVoicings(note, note)
            major7.forEach { chordDatabase[it] = note + "7"}
            majorSeventhChordVoicings[note] = major7

            val minor7 = findMinorSeventhChordVoicings(note, note)
            minor7.forEach {chordDatabase[it] = note + "m7"}
            minorSeventhChordVoicings[note] = minor7
        }
    }



    fun voicingToString(voicing: List<Int>): String {
        return voicing.joinToString("") { fret ->
            when {
                fret == -1 -> "X"
                fret < 10 -> fret.toString()
                else -> ('A' + fret - 9).toString()
            }
        }
    }


    fun parseChord(chordName: String, maxFrets: Int = 12): List<List<Int>> {
        val normalized = chordName.uppercase().trim()
        val (rootNote, chordType) = extractRootAndType(normalized)

        return when (chordType) {
            "" -> findMajorChordVoicings(rootNote, rootNote, maxFrets = maxFrets)
            "7", "⁷" -> findMajorSeventhChordVoicings(rootNote, rootNote, maxFrets = maxFrets)
            "M" -> findMinorChordVoicings(rootNote, rootNote, maxFrets = maxFrets)
            "M7", "M⁷" -> findMinorSeventhChordVoicings(rootNote, rootNote, maxFrets = maxFrets)
            else -> throw IllegalArgumentException("Unknown chord type: $chordType in chord $chordName")
        }
    }

    private fun extractRootAndType(normalizedChord: String): Pair<String, String> {
        if (normalizedChord.isEmpty()) throw IllegalArgumentException("Empty chord name")

        val rootEndIndex = when {
            normalizedChord.length >= 2 && (normalizedChord[1] == '#' || normalizedChord[1] == 'B') -> 2
            else -> 1
        }

        val rootNote = normalizedChord.substring(0, rootEndIndex)
        val chordType = normalizedChord.substring(rootEndIndex)

        return Pair(rootNote, chordType)
    }

    fun identifyChord(noteOffsets: List<Int>): String? {
        if (noteOffsets.isEmpty()) return null
        return chordDatabase.getOrDefault(noteOffsets, null)
    }
}