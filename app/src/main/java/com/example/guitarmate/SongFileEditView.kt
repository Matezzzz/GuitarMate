package com.example.guitarmate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FileContentsEditView(
    fileContents: String,
    modifier: Modifier = Modifier,
    onContentChange: (String) -> Unit = {}
) {
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(convertSpacesToDashesInTabs(fileContents)))
    }

    val cursorPos = textFieldValue.selection.start

    val suggestions = remember(textFieldValue.text) {
        buildSuggestions(textFieldValue.text)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(Color.White)
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(Color(0xFFF9F9F9))
                .padding(horizontal = 8.dp),
        ) {
            items(suggestions) { suggestion ->
                AssistChip(
                    onClick = {
                        val newContent = insertSuggestion(
                            textFieldValue.text,
                            cursorPos,
                            suggestion
                        )
                        val newCursorPos = cursorPos + suggestion.cursorOffset
                        textFieldValue = TextFieldValue(
                            newContent,
                            TextRange(newCursorPos)
                        )
                        onContentChange(newContent)
                    },
                    label = { Text(suggestion.label, fontSize = 12.sp, color = Color.Black) },
                    modifier = Modifier.padding(4.dp),
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = Color(0xFFADD8E6)
                    )
                )
            }
        }

        TextField(
            value = textFieldValue,
            onValueChange = { newValue ->
                val shouldNormalize = newValue.text.length > textFieldValue.text.length
                val content = if (shouldNormalize) normalizeTabBlocks(newValue.text) else newValue.text
                val newCursorPos = newValue.selection.start
                textFieldValue = TextFieldValue(
                    content,
                    TextRange(newCursorPos.coerceAtMost(content.length))
                )
                onContentChange(content)
            },
            textStyle = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = Color(0xFF555555)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            colors = TextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                unfocusedIndicatorColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent
            )
        )
    }
}

data class Suggestion(val label: String, val insertText: String, val cursorOffset: Int = insertText.length)

fun buildSuggestions(fileContents: String): List<Suggestion> {
    val suggestions = mutableListOf<Suggestion>()

    suggestions.add(Suggestion("🎸 Tab", "\n```\n-\n-\n-\n-\n-\n-\n```"))

    val chordRegex = """\[([^\]]+)\]""".toRegex()
    val foundChords = chordRegex.findAll(fileContents)
        .map { it.groupValues[1] }
        .distinct()
        .toList()

    foundChords.forEach { chord ->
        suggestions.add(Suggestion(chord, "[$chord]"))
    }

    suggestions.add(Suggestion("[]", "[]", cursorOffset = 1))

    return suggestions
}

fun insertSuggestion(
    content: String,
    cursorPos: Int,
    suggestion: Suggestion
): String {
    return content.substring(0, cursorPos) + suggestion.insertText + content.substring(cursorPos)
}

fun convertSpacesToDashesInTabs(content: String): String {
    val lines = content.split("\n").toMutableList()
    var i = 0

    while (i < lines.size) {
        if (lines[i].trim() == "```") {
            i++
            while (i < lines.size && lines[i].trim() != "```") {
                if (lines[i].startsWith("-")) {
                    lines[i] = lines[i].replace(' ', '-')
                }
                i++
            }
        }
        i++
    }

    return lines.joinToString("\n")
}

fun normalizeTabBlocks(content: String): String {
    val lines = content.split("\n").toMutableList()
    var i = 0

    while (i < lines.size) {
        if (lines[i].trim() == "```") {
            i++
            val tabLineIndices = mutableListOf<Int>()

            while (i < lines.size && lines[i].trim() != "```") {
                if (lines[i].startsWith("-")) {
                    tabLineIndices.add(i)
                }
                i++
            }

            if (tabLineIndices.isNotEmpty()) {
                val maxLen = tabLineIndices.maxOf { lines[it].length }
                for (idx in tabLineIndices) {
                    lines[idx] = lines[idx].padEnd(maxLen, '-')
                }
            }
        }
        i++
    }

    return lines.joinToString("\n")
}
