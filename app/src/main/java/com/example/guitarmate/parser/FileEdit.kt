package com.example.guitarmate.parser

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.guitarmate.parser.GuitarFileParsing.formattingModifications
import com.example.guitarmate.parser.GuitarFileParsing.parseContents
import kotlin.math.min

object FileFormatting{
    // Two steps:
    // a) Check for old vs new, based on cursor pos. This should remove template names, and open brackets.
    // b) Reformat tabs. This can be done only by reformatting the new document
    // c) Combine modifications that would be produced by both steps. Apply them to the new text to get the final result.

    fun formatFileAfterEdit(oldContents: TextFieldValue, newContents: TextFieldValue) : TextFieldValue
    {
        val oldParsed = parseContents(oldContents.text, false)
        val newParsed = parseContents(newContents.text, false);

        val modifications = mutableListOf<GuitarTabParsing.Modification>()

        val deletedSomething = newContents.text.length < oldContents.text.length
        if (deletedSomething){
            // Check whether we deleted something inside a template/chord tag. If that was the case, delete the entire thing
            // TODO: Chord tags.
            oldParsed.elements.forEach { elem ->
                when (elem) {
                    is GuitarFileParsing.ContentElement.TemplateReference -> {
                        if (elem.range.contains(oldContents.selection.start)){
                            val tmp_start = newContents.text.lastIndexOf('$', oldContents.selection.start)
                            val tmp_end = min(
                                newContents.text.indexOf('$', oldContents.selection.start),
                                newContents.text.lastIndexOf('\n', oldContents.selection.start)
                            )
                            modifications.add(GuitarTabParsing.Modification.Delete(tmp_start, tmp_end))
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
                    val pos = modification.position + modification.length
                    newText = newText.substring(0, pos) + newText.substring(pos+modification.length)
                    modificationDelta -= modification.length
                    if (cursorPos > pos) cursorPos -= modification.length
                }
            }
        }
        return TextFieldValue(newText, TextRange(cursorPos))
    }
}