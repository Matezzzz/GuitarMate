package com.example.guitarmate.parser

object GuitarTabParsing{

    data class TabLine(val line: String, val offset: Int)
    data class ParsedTab(val lines : List<TabLine>)

    open class Modification (val position: Int){
        class Insert(position: Int, val contents: String) : Modification(position)
        class Delete(position: Int, val length: Int) : Modification(position)
    }

    fun parseTab(lines: List<String>, tabOffset: Int): ParsedTab{
        var offset = 0;
        val tabLines = lines.map {
            val o = offset
            offset += it.length + 1
            return@map TabLine(it, o + tabOffset)
        }
        return ParsedTab(tabLines)
    }


    fun tabFormatModifications(tab: ParsedTab) : List<Modification> {
        val lineLengths = tab.lines.map {it.line.length}
        val maxLength = lineLengths.max()
        val minLength = lineLengths.min()

        // perfectly aligned - we don't need to do anything
        if (minLength == maxLength) return emptyList()

        val modifications = mutableListOf<Modification>()
        if (minLength == maxLength - 1){
            // Two options here:
            // a) count(maxLength) == 1, count(minLength) == rest. This means we'd want to pad the remaining lines,
            // b) count(maxLength) > 1. This means we want to delete - the user likely got here by deleting 2 characters from a larger tab
            val maxLengthCount = lineLengths.count { it == maxLength }
            if (maxLengthCount == 1){
                // We will be padding!
                tab.lines.forEach { line ->
                    if (line.line.length == minLength) {
                        modifications.add(
                            Modification.Insert(
                                line.offset + minLength,
                                "-"
                            )
                        )
                    }
                }
            } else {
                // We want to delete
                tab.lines.forEach { line ->
                    if (line.line.length == maxLength) {
                        modifications.add(
                            Modification.Delete(
                                line.offset + minLength,
                                1
                            )
                        )
                    }
                }
            }
        } else {
            // -> minLength < maxLength - 1. The gap is larger - we want to trim the long rows to fix this.
            tab.lines.forEach { line ->
                // the number of characters to remove = so that the new length is minLength + 1
                val delta = line.line.length - minLength - 1
                if (delta > 0){
                    modifications.add(
                        Modification.Delete(
                            line.offset + minLength + 1,
                            delta)
                    )
                }
            }
        }
        return modifications
    }
}