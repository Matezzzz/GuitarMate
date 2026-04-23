package com.example.guitarmate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Text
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
import com.example.guitarmate.parser.GuitarFileParsing

@Composable
fun FileContentsEditView(
    fileContents: String,
    modifier: Modifier = Modifier,
    onContentChange: (String) -> Unit = {}
) {
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(fileContents))
    }
    val parsedContents = remember(textFieldValue.text) {
        GuitarFileParsing.parseContents(fileContents, false)
    }


    val basicSuggestions = remember { buildBasicSuggestions()}
    val chordSuggestions = remember(textFieldValue.text) { buildChordSuggestions(textFieldValue.text) }
    val templateSuggestions = remember(parsedContents) {buildTemplateSuggestions(parsedContents.templates)}



    fun editTextContents(newValue: TextFieldValue){
        textFieldValue = newValue
        onContentChange(newValue.text)
    }

    val scrollState = rememberScrollState();

    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(Color.White)
    ) {
        SuggestionsContainer(
            basicSuggestions,
            Color(0xFFFFCCCC),
            textFieldValue,
            ::editTextContents
        )
        SuggestionsContainer(
            chordSuggestions,
            Color(0xFFCCFFFF),
            textFieldValue,
            ::editTextContents
        )
        SuggestionsContainer(
            templateSuggestions,
            Color(0xFFCCFFCC),
            textFieldValue,
            ::editTextContents
        )

        Box(modifier= Modifier.fillMaxWidth().verticalScroll(scrollState)) {
            BasicTextField(
                value = textFieldValue,
                onValueChange = { newValue ->
                    val shouldNormalize = newValue.text.length > textFieldValue.text.length
                    val content =
                        if (shouldNormalize) normalizeTabBlocks(newValue.text) else newValue.text
                    textFieldValue = TextFieldValue(
                        content,
                        newValue.selection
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
                    .padding(12.dp, 3.dp)
            )
        }
    }
}

data class Suggestion(
    val label: String,
    val insertText: String,
    val cursorOffset: Int = insertText.length
)




@Composable
fun SuggestionsContainer(suggestions: List<Suggestion>, foregroundColor: Color, currentText: TextFieldValue, editMethod: (TextFieldValue) -> Unit = {}) {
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
                    var newText = currentText.text

                    // Remove anything selected (we are replacing it with the button)
                    if (currentText.selection.start != currentText.selection.end){
                        newText = newText.substring(0, currentText.selection.start) + newText.substring(currentText.selection.end)
                    }

                    newText = insertSuggestion(newText, currentText.selection.start, suggestion)
                    editMethod(TextFieldValue(newText, TextRange(currentText.selection.start+suggestion.cursorOffset)))
                },
                label = { Text(suggestion.label, fontSize = 12.sp, color = Color.Black) },
                modifier = Modifier.padding(4.dp),
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = foregroundColor
                )
            )
        }
    }
}



fun buildBasicSuggestions(): List<Suggestion> {
    return listOf(
        Suggestion("🎸 Tab", "#tab\n\n\n\n\n\n\n#end"),
        Suggestion("↓", "/d"),
        Suggestion("↑", "/u"),
        Suggestion("○", "/t")
    )
}


fun buildChordSuggestions(fileContents: String): List<Suggestion> {
    val chordRegex = """\[([^]]+)]""".toRegex()
    val suggestions = chordRegex.findAll(fileContents)
        .map { it.groupValues[1] }
        .distinct()
        .map{Suggestion(it, "[$it]")}
        .toMutableList()
    suggestions.add(Suggestion("[]", "[]", cursorOffset = 1))
    return suggestions
}

fun buildTemplateSuggestions(templates: Map<String, GuitarFileParsing.Template>): List<Suggestion>{
    return templates.keys.map {tmp -> Suggestion(tmp, "$$tmp") }
}


fun insertSuggestion(
    content: String,
    cursorPos: Int,
    suggestion: Suggestion
): String {
    return content.substring(0, cursorPos) + suggestion.insertText + content.substring(cursorPos)
}

fun normalizeTabBlocks(content: String): String {
    val lines = content.split("\n").toMutableList()
    var i = 0

    while (i < lines.size) {
        if (lines[i].startsWith("#tab ")) {
            i++
            val tabLineIndices = mutableListOf<Int>()

            while (i < lines.size && lines[i].trim() != "#end") {
                tabLineIndices.add(i)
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
