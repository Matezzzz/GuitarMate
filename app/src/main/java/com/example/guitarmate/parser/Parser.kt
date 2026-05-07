package com.example.guitarmate.parser

import com.example.guitarmate.parser.GuitarTabParsing.parseTab
import com.example.guitarmate.parser.GuitarTabParsing.tabFormatModifications


object GuitarFileParsing{
    sealed class Template {
        data class TabTemplate(val lines: List<String>) : Template()
        data class RegularTemplate(val content: ParsedContents) : Template()
    }
    data class Range(val start: Int, val length: Int){
        fun contains(x: Int): Boolean{
            return start <= x && x < start+length
        }
    }

    sealed class ContentElement {
        data class NameLine(val name: String) : ContentElement()
        data class AuthorLine(val author: String): ContentElement()
        data class CapoLine(val capo: Int) : ContentElement()
        data class HeaderLine(val header: String) : ContentElement()
        data class TabBlock(val range: Range, val name: String, val lines: List<String>, val isTemplate: Boolean) : ContentElement()
        data class TextTemplateBlock(val range: Range, val contents: String) : ContentElement()
        data class TextLine(val range: Range, val text: String) : ContentElement()
        data class TemplateReference(val range: Range, val templateList: List<String>) : ContentElement()
        class BlankLine : ContentElement()
        data class Error(val message: String) : ContentElement()
    }
    data class ParsedContents(val elements: List<ContentElement>, val templates: Map<String, Template>)

    fun parseContents(contents: String, shouldExpandTemplates: Boolean, metadataOnly: Boolean = false): ParsedContents{
        val result = parseInternal(contents.split("\n"),  metadataOnly)
        return if (shouldExpandTemplates) expandTemplates(result) else result
    }

    private fun parseInternal(lines: List<String>, metadataOnly: Boolean = false): ParsedContents{
        val templates = mutableMapOf<String, Template>()
        val elements = mutableListOf<ContentElement>()
        var i = 0

        var line: String = lines[0]
        var offset = 0
        fun nextLine(): Boolean{
            i++
            if (i >= lines.size) return false
            line = lines[i]
            offset += lines[i-1].length + 1
            return true
        }

        while (i < lines.size) {
            when {
                line.startsWith("#") -> {
                    // This is a command line
                    val commandParts = line.substring(1).split(Regex("\\s+"), 2)
                    val command = commandParts[0]
                    val args = if (commandParts.size == 2) commandParts[1] else ""

                    when (command) {
                        "name" -> {
                            elements.add(ContentElement.NameLine(args))
                            nextLine()
                        }
                        "artist", "author" -> {
                            elements.add(ContentElement.AuthorLine(args))
                            nextLine()
                        }
                        "capo" -> {
                            val capo = args.toIntOrNull()
                            if (capo == null){
                                elements.add(ContentElement.Error("Invalid capo value."))
                            } else {
                                elements.add(ContentElement.CapoLine(capo))
                            }
                            nextLine()
                        }
                        "header" -> {
                            elements.add(ContentElement.HeaderLine(args))
                            nextLine()
                        }
                        "tab" -> {
                            if (metadataOnly) {
                                nextLine()
                                continue
                            }
                            val start = offset + line.length + 1
                            val tabLines = mutableListOf<String>()
                            while (nextLine() && !line.startsWith("#end")) {
                                tabLines.add(line)
                            }
                            val end = offset - 1
                            if (!nextLine()) {
                                elements.add(ContentElement.Error("Template block without an #end present."))
                            }
                            // no template name: This block should be present here, directly
                            val isTemplate = args != ""
                            elements.add(
                                ContentElement.TabBlock(
                                    Range(start, end - start),
                                    args,
                                    tabLines,
                                    isTemplate
                                )
                            )
                            if (isTemplate) {
                                if (!args.all { it.isLetterOrDigit() || it == '_' }) {
                                    elements.add(ContentElement.Error("Invalid tab template name: $args"))
                                    continue
                                }
                                templates[args] = Template.TabTemplate(tabLines)
                            }
                        }

                        "begin" -> {
                            if (metadataOnly){
                                nextLine()
                                continue
                            }
                            val start = offset
                            val contentLines = mutableListOf<String>()
                            while (nextLine() && !line.startsWith("#end")) {
                                contentLines.add(line)
                            }
                            val end = offset
                            if (!nextLine()) {
                                elements.add(ContentElement.Error("Template block without an #end present."))
                            }
                            if (!args.all { it.isLetterOrDigit() || it == '_' }) {
                                elements.add(ContentElement.Error("Invalid template name: $args"))
                            } else {
                                val content = contentLines.joinToString("\n")
                                elements.add(
                                    ContentElement.TextTemplateBlock(
                                        Range(
                                            start,
                                            end - start
                                        ), content
                                    )
                                )
                                templates[args] = Template.RegularTemplate(parseInternal(contentLines, false))
                            }
                        }
                        "template" -> {
                            if (!metadataOnly) {
                                val templateList = args.trimEnd().split(" ")
                                elements.add(ContentElement.TemplateReference(Range(offset, line.length), templateList))
                            }
                            nextLine()
                        }
                        else -> {
                            elements.add(ContentElement.Error("Invalid command: $line"))
                            nextLine()
                        }
                    }
                }
                line.isBlank() -> {
                    if (!metadataOnly){
                        elements.add(ContentElement.BlankLine())
                    }
                    nextLine()
                }
                else -> {
                    if (!metadataOnly) {
                        elements.add(ContentElement.TextLine(Range(offset, line.length), line))
                    }
                    nextLine()
                }
            }
        }
        return ParsedContents(elements, templates)
    }

    fun expandTemplates(contents: ParsedContents) : ParsedContents {
        return ParsedContents(contents.elements.flatMap { elem ->
            when (elem) {
                is ContentElement.TemplateReference -> {
                    val templates = elem.templateList.map { contents.templates[it] }
                    if (templates.any { it == null }) {
                        return@flatMap listOf(ContentElement.Error("Template name was not found"))
                    }
                    if (templates.size == 1) {
                        val template = templates[0]
                        if (template is Template.RegularTemplate) {
                            return@flatMap template.content.elements
                        } else if (template is Template.TabTemplate) {
                            return@flatMap listOf(
                                ContentElement.TabBlock(
                                    Range(0, 0),
                                    elem.templateList[0],
                                    template.lines,
                                    false
                                )
                            )
                        }
                    } else {
                        if (!templates.all { it is Template.TabTemplate }) {
                            return@flatMap listOf(ContentElement.Error("Using non-tab templates in a line with multiple templates is not supported"))
                        }
                        return@flatMap listOf(
                            ContentElement.TabBlock(
                                Range(0, 0),
                                "",
                                mergeTabBlocks(templates.map { (it as Template.TabTemplate).lines }),
                                false
                            )
                        )
                    }
                    return@flatMap listOf(elem)
                }

                else -> return@flatMap listOf(elem)
            }
        }, contents.templates)
    }

    private fun mergeTabBlocks(tabBlockLines: List<List<String>>): List<String>{
        val result = MutableList(6){""}
        tabBlockLines.forEach { tabBlock -> tabBlock.forEachIndexed {i, line -> result[i] += line }}
        return result
    }

    // Get a list of modifications required so text would be formatted correctly
    fun formattingModifications(contents: ParsedContents): List<GuitarTabParsing.Modification>{
        return contents.elements.flatMap{x -> formatElement(x)}
    }

    private fun formatElement(elem: ContentElement): List<GuitarTabParsing.Modification>{
        return when (elem){
            is ContentElement.TabBlock -> tabFormatModifications(parseTab(elem.lines, elem.range.start))
            else -> emptyList()
        }
    }
}


