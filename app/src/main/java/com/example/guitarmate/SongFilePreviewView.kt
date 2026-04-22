package com.example.guitarmate

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.guitarmate.chords.prepareChord

@Composable
fun FileContentsPreviewView(
    fileContents: String,
    modifier: Modifier = Modifier,
    onChordClick: (String) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        val lines = fileContents.split("\n")
        var i = 0

        while (i < lines.size) {
            val line = lines[i]
            when {
                line.startsWith("#") -> {}
                line.trim() == "```" -> {
                    i++
                    val tabsLines = mutableListOf<String>()
                    while (i < lines.size && lines[i].trim() != "```") {
                        if (lines[i].startsWith("-")) {
                            tabsLines.add(lines[i])
                        }
                        i++
                    }
                    if (tabsLines.isNotEmpty()) {
                        TabsPreviewView(tabsLines)
                    }
                    i--
                }
                line.isBlank() -> {
                    Text("", modifier = Modifier.padding(vertical = 4.dp))
                }
                else -> {
                    RenderLineWithChords(line, onChordClick = onChordClick)
                }
            }
            i++
        }
    }
}

@Composable
fun RenderLineWithChords(line: String, onChordClick: (String) -> Unit = {}) {
    val chordPattern = Regex("\\[([^]]+)]")

    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        val parts = mutableListOf<Pair<String, Boolean>>()
        var lastEnd = 0

        chordPattern.findAll(line).forEach { match ->
            if (match.range.first > lastEnd) {
                parts.add(Pair(line.substring(lastEnd, match.range.first), false))
            }
            parts.add(Pair(match.groupValues[1], true))
            lastEnd = match.range.last + 1
        }

        if (lastEnd < line.length) {
            parts.add(Pair(line.substring(lastEnd), false))
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            parts.forEach { (text, isChord) ->
                if (isChord) {
                    Text(
                        text = prepareChord(text),
                        fontSize = 13.sp,
                        color = Color(0xFF0066CC),
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .background(Color(0xFFE8F0FF), shape = RoundedCornerShape(3.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .clickable { onChordClick(text) }
                    )
                } else {
                    Text(
                        text = text,
                        fontSize = 14.sp,
                        color = Color(0xFF555555)
                    )
                }
            }
        }
    }
}
