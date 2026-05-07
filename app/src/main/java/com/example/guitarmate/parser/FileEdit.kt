package com.example.guitarmate.parser

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.guitarmate.parser.GuitarFileParsing.formattingModifications
import com.example.guitarmate.parser.GuitarFileParsing.parseContents

object FileFormatting{
    // Three steps:
    // a) Check for old vs new, based on cursor pos. This should remove template names, and open brackets.
    // b) Reformat tabs. This can be done only by reformatting the new document
    // c) Combine modifications that would be produced by both steps. Apply them to the new text to get the final result.

    fun formatFileAfterEdit(oldContents: TextFieldValue, newContents: TextFieldValue) : TextFieldValue
    {
        val oldParsed = parseContents(oldContents.text, false)
        val newParsed = parseContents(newContents.text, false)

        val modifications = mutableListOf<GuitarTabParsing.Modification>()

        // Did we delete a single character?
        val simpleDeletion = newContents.text.length == oldContents.text.length - 1
        if (simpleDeletion){
            // Check whether we deleted something inside a template/chord tag. If that was the case, delete the entire thing
            val removedPosition = newContents.selection.start
            val removedChar = oldContents.text[removedPosition]

            if (removedChar == '['){
                val closingPos = newContents.text.indexOf(']', removedPosition)
                val length = closingPos - removedPosition
                if (closingPos != -1 && length < 5) // length < 5 -> sanity check, do not delete huge parts of document
                    modifications.add(GuitarTabParsing.Modification.Delete(removedPosition, length))
            }
            if (removedChar == ']') {
                val openingPos = newContents.text.lastIndexOf('[', removedPosition)
                val length = removedPosition - openingPos
                if (openingPos != -1 && length < 5)
                    modifications.add(GuitarTabParsing.Modification.Delete(openingPos, length))
            }
            oldParsed.elements.forEach { elem ->
                when (elem) {
                    is GuitarFileParsing.ContentElement.TemplateReference -> {
                        if (elem.range.contains(removedPosition)){
                            val tmpStart = newContents.text.lastIndexOfAny(charArrayOf(' ', '\n'), removedPosition)

                            var tmpEnd = newContents.text.indexOfAny(charArrayOf('\n', ' '), removedPosition)
                            if (tmpEnd == -1)
                                tmpEnd = newContents.text.length
                            val length = tmpEnd - tmpStart

                            modifications.add(GuitarTabParsing.Modification.Delete(tmpStart, length))
                        }
                    }
                    else -> {}
                }
            }
        }
        modifications.addAll(formattingModifications(newParsed))


        val modificationsSorted = modifications.sortedBy { it.position }


        var modificationDelta = 0
        var cursorPos = newContents.selection.start

        var newText = newContents.text
        modificationsSorted.forEach { modification ->
            when (modification){
                is GuitarTabParsing.Modification.Insert -> {
                    val pos = modification.position + modificationDelta
                    newText = newText.substring(0, pos) + modification.contents + newText.substring(pos)
                    modificationDelta += modification.contents.length
                    if (cursorPos > pos) cursorPos += modification.contents.length
                }
                is GuitarTabParsing.Modification.Delete -> {
                    val pos = modification.position + modificationDelta
                    newText = newText.substring(0, pos) + newText.substring(pos+modification.length)
                    modificationDelta -= modification.length
                    if (cursorPos > pos) cursorPos -= modification.length
                }
            }
        }
        return TextFieldValue(newText, TextRange(cursorPos, cursorPos + newContents.selection.length))
    }
}