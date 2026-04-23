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

sealed class Template {
    data class TabTemplate(val name: String, val lines: List<String>) : Template()
    data class RegularTemplate(val name: String, val content: String) : Template()
}

data class ParsedContent(
    val elements: List<ContentElement>,
    val templates: Map<String, Template>
)

sealed class ContentElement {
    data class TabBlock(val lines: List<String>) : ContentElement()
    data class TextLine(val text: String) : ContentElement()
    data class TemplateReference(val names: List<String>) : ContentElement()
    data class Error(val message: String) : ContentElement()
    data object BlankLine : ContentElement()
}

fun parseFileContent(fileContents: String): ParsedContent {
    val lines = fileContents.split("\n")
    val templates = mutableMapOf<String, Template>()
    val elements = mutableListOf<ContentElement>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        when {
            line.startsWith("#tab ") -> {
                val name = line.substringAfter("#tab ").trim()
                if (name.isEmpty() || !name.all { it.isLetterOrDigit() || it == '_' }) {
                    elements.add(ContentElement.Error("Invalid tab template name: $name"))
                    i++
                    continue
                }
                i++
                val tabLines = mutableListOf<String>()
                while (i < lines.size && !lines[i].startsWith("#end")) {
                    tabLines.add(lines[i])
                    i++
                }
                if (tabLines.isNotEmpty()) {
                    templates[name] = Template.TabTemplate(name, tabLines)
                    elements.add(ContentElement.TabBlock(tabLines))
                }
                i++ // skip #end
            }
            line.startsWith("#begin ") -> {
                val name = line.substringAfter("#begin ").trim()
                if (name.isEmpty() || !name.all { it.isLetterOrDigit() || it == '_' }) {
                    elements.add(ContentElement.Error("Invalid template name: $name"))
                    i++
                    continue
                }
                i++
                val contentLines = mutableListOf<String>()
                while (i < lines.size && !lines[i].startsWith("#end")) {
                    contentLines.add(lines[i])
                    i++
                }
                val content = contentLines.joinToString("\n")
                templates[name] = Template.RegularTemplate(name, content)
                i++ // skip #end
            }
            line.isBlank() -> {
                elements.add(ContentElement.BlankLine)
                i++
            }
            line.startsWith("#") -> {
                i++
            }
            else -> {
                elements.add(ContentElement.TextLine(line))
                i++
            }
        }
    }

    return ParsedContent(elements, templates)
}

fun expandTemplateReference(reference: String, templates: Map<String, Template>): Result<ContentElement> {
    val names = reference.split("$").filter { it.isNotEmpty() }
    if (names.isEmpty()) {
        return Result.failure(Exception("Empty template reference"))
    }

    val resolvedTemplates = mutableListOf<Template>()
    for (name in names) {
        val template = templates[name]
            ?: return Result.failure(Exception("Template not found: $name"))
        resolvedTemplates.add(template)
    }

    // Check all are tabs or all are regular
    val allTabs = resolvedTemplates.all { it is Template.TabTemplate }
    val allRegular = resolvedTemplates.all { it is Template.RegularTemplate }

    return when {
        allTabs -> {
            val tabLinesAll = resolvedTemplates.map { (it as Template.TabTemplate).lines }

            val tabLines = MutableList(6){""}
            tabLinesAll.forEach { it.withIndex().forEach {(i, value) -> tabLines[i] += value} }

            Result.success(ContentElement.TabBlock(tabLines))
        }
        allRegular -> {
            if (resolvedTemplates.size > 1) {
                Result.failure(Exception("Cannot concatenate multiple regular templates"))
            } else {
                val content = (resolvedTemplates[0] as Template.RegularTemplate).content
                Result.success(ContentElement.TextLine(content))
            }
        }
        else -> Result.failure(Exception("Cannot mix tab and regular templates"))
    }
}

@Composable
fun FileContentsPreviewView(
    fileContents: String,
    modifier: Modifier = Modifier,
    onChordClick: (String) -> Unit = {}
) {
    val parsed = parseFileContent(fileContents)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        parsed.elements.forEach { element ->
            when (element) {
                is ContentElement.TabBlock -> {
                    TabsPreviewView(element.lines)
                }
                is ContentElement.TextLine -> {
                    RenderTextLineWithReferences(element.text, parsed.templates, onChordClick)
                }
                is ContentElement.BlankLine -> {
                    Text("", modifier = Modifier.padding(vertical = 4.dp))
                }
                is ContentElement.Error -> {
                    Text(
                        text = "Error: ${element.message}",
                        fontSize = 12.sp,
                        color = Color.Red,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                is ContentElement.TemplateReference -> {

                }
            }
        }
    }
}

@Composable
fun RenderTextLineWithReferences(
    line: String,
    templates: Map<String, Template>,
    onChordClick: (String) -> Unit
) {
    val referencePattern = Regex("\\$([a-zA-Z0-9_]+(?:\\$[a-zA-Z0-9_]+)*)")

    val parts = mutableListOf<Pair<String, Boolean>>() // (content, isReference)
    var lastEnd = 0

    referencePattern.findAll(line).forEach { match ->
        if (match.range.first > lastEnd) {
            parts.add(Pair(line.substring(lastEnd, match.range.first), false))
        }
        parts.add(Pair(match.groupValues[0], true))
        lastEnd = match.range.last + 1
    }

    if (lastEnd < line.length) {
        parts.add(Pair(line.substring(lastEnd), false))
    }

    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        parts.forEach { (content, isReference) ->
            if (isReference) {
                val refWithoutDollar = content.removePrefix("$")
                val result = expandTemplateReference(content, templates)
                result.onSuccess { element ->
                    when (element) {
                        is ContentElement.TabBlock -> TabsPreviewView(element.lines)
                        is ContentElement.TextLine -> {
                            element.text.split("\n").forEach { singleLine ->
                                if (singleLine.isNotEmpty()) {
                                    RenderLineWithChords(singleLine, onChordClick)
                                }
                            }
                        }
                        else -> {}
                    }
                }
                result.onFailure { error ->
                    Text(
                        text = "Error expanding $refWithoutDollar: ${error.message}",
                        fontSize = 12.sp,
                        color = Color.Red
                    )
                }
            } else {
                if (content.isNotEmpty()) {
                    RenderLineWithChords(content, onChordClick)
                }
            }
        }
    }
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
    val tokenPattern = Regex("\\[([^]]+)]|/(d|u|t)")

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
