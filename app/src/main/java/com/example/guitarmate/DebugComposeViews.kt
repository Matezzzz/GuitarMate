package com.example.guitarmate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.guitarmate.chords.ChordDatabase
import com.example.guitarmate.chords.ChordDiagramView
import com.example.guitarmate.ui.theme.GuitarMateTheme

@Composable
fun ChordDebugView(modifier: Modifier = Modifier) {
    val pureVoicings = ChordDatabase.findMajorChordVoicings("C", includeFifthInversions = false)
    val withInversions = ChordDatabase.findMajorChordVoicings("C", includeFifthInversions = true)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "C Major Voicings (Root only)",
            fontSize = 18.sp,
            color = Color(0xFF333333),
            modifier = Modifier.padding(bottom = 12.dp)
        )
        pureVoicings.forEach { voicing ->
            Text(
                text = ChordDatabase.voicingToString(voicing),
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp,
                color = Color(0xFF555555))
        }

        Text(
            text = "C Major Voicings (Root or Fifth)",
            fontSize = 18.sp,
            color = Color(0xFF333333),
            modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
        )
        withInversions.forEach { voicing ->
            Text(
                text = ChordDatabase.voicingToString(voicing),
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp,
                color = Color(0xFF555555))
        }
    }
}

@Composable
@Preview(name="Chord Debug")
fun ChordDebugPreview() {
    GuitarMateTheme {
        ChordDebugView()
    }
}

@Composable
fun ChordDiagramPreview(modifier: Modifier = Modifier) {
    val pureVoicings = ChordDatabase.findSeventhChordVoicings("A", includeFifthInversions = false)

    val voicing = pureVoicings[0]

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF111111))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "C Major - First Voicing",
            fontSize = 20.sp,
            color = Color(0xFF333333),
            modifier = Modifier.padding(bottom = 24.dp)
        )

        if (pureVoicings.isNotEmpty()) {
            val firstVoicing = voicing
            ChordDiagramView(firstVoicing)

            Text(
                text = ChordDatabase.voicingToString(voicing),
                fontFamily = FontFamily.Monospace,
                fontSize = 16.sp,
                color = Color(0xFF555555),
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
@Preview(name="Chord Diagram")
fun ChordDiagramPreviewPreview() {
    GuitarMateTheme {
        ChordDiagramPreview()
    }
}