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
import com.example.guitarmate.parser.GuitarFileParsing
import com.example.guitarmate.parser.ParsedGuitarFilePreview


@Composable
fun FileContentsPreviewView(
    fileContents: String,
    modifier: Modifier = Modifier,
    onChordClick: (String) -> Unit = {}
) {
    val parsed = GuitarFileParsing.parseContents(fileContents.split("\n"), true)
    ParsedGuitarFilePreview(parsed, modifier, onChordClick)
}



enum class TokenType { TEXT, CHORD, STRUM }
data class LineToken(val text: String, val type: TokenType)

fun strumSymbol(type: String) = when (type) {
    "d" -> "↓"
    "u" -> "↑"
    "t" -> "●"
    else -> type
}

@Composable
fun RenderLineWithChords(line: String, onChordClick: (String) -> Unit = {}) {
    val tokenPattern = Regex("\\[([^]]+)]|/([dut])")

    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        val parts = mutableListOf<LineToken>()
        var lastEnd = 0

        tokenPattern.findAll(line).forEach { match ->
            if (match.range.first > lastEnd) {
                parts.add(LineToken(line.substring(lastEnd, match.range.first), TokenType.TEXT))
            }
            when {
                match.groupValues[1].isNotEmpty() -> parts.add(LineToken(match.groupValues[1], TokenType.CHORD))
                match.groupValues[2].isNotEmpty() -> parts.add(LineToken(match.groupValues[2], TokenType.STRUM))
            }
            lastEnd = match.range.last + 1
        }

        if (lastEnd < line.length) {
            parts.add(LineToken(line.substring(lastEnd), TokenType.TEXT))
        }

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            parts.forEach { token ->
                when (token.type) {
                    TokenType.CHORD -> Text(
                        text = prepareChord(token.text),
                        fontSize = 13.sp,
                        color = Color(0xFF0066CC),
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .background(Color(0xFFE8F0FF), shape = RoundedCornerShape(3.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .clickable { onChordClick(token.text) }
                    )
                    TokenType.STRUM -> Text(
                        text = strumSymbol(token.text),
                        fontSize = 13.sp,
                        color = Color(0xFFCC0000),
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .background(Color(0xFFFFEEEE), shape = RoundedCornerShape(3.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    TokenType.TEXT -> Text(
                        text = token.text,
                        fontSize = 14.sp,
                        color = Color(0xFF555555)
                    )
                }
            }
        }
    }
}
