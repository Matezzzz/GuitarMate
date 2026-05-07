package com.example.guitarmate

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.guitarmate.chords.ChordDatabase
import com.example.guitarmate.chords.prepareChord

data class ChordBlock(
    val positions: List<Int>,
    val frets: List<Pair<Int, Char>>,
    val chordName: String?
)

fun identifyChordBlocks(fretsByPosition: Map<Int, List<Pair<Int, Char>>>): List<ChordBlock> {
    val groupedPositions = fretsByPosition.filter { it.value.size > 1 }.keys.sorted()
    if (groupedPositions.isEmpty()) return emptyList()

    val blocks = mutableListOf<ChordBlock>()
    var currentBlock = mutableListOf<Int>()

    for (pos in groupedPositions) {
        if (currentBlock.isEmpty() || pos == currentBlock.last() + 1) {
            currentBlock.add(pos)
        } else {
            if (currentBlock.isNotEmpty()) {
                blocks.add(createChordBlock(currentBlock, fretsByPosition))
            }
            currentBlock = mutableListOf(pos)
        }
    }

    if (currentBlock.isNotEmpty()) {
        blocks.add(createChordBlock(currentBlock, fretsByPosition))
    }

    return blocks
}

fun createChordBlock(positions: List<Int>, fretsByPosition: Map<Int, List<Pair<Int, Char>>>): ChordBlock {
    val allFrets = positions.flatMap { pos -> fretsByPosition[pos] ?: emptyList() }
    val voicing = MutableList(6) { -1 }

    allFrets.forEach { (stringIndex, fretChar) ->
        val fretValue = fretChar.toString().toIntOrNull() ?: return@forEach
        if (fretValue > voicing[stringIndex]) {
            voicing[stringIndex] = fretValue
        }
    }

    val chordName = try {
        ChordDatabase.identifyChord(voicing.reversed())
    } catch (_: Exception) {
        null
    }

    return ChordBlock(positions, allFrets, chordName)
}

@Composable
fun TabsPreviewView(tabName: String, tabsLines: List<String>, modifier: Modifier = Modifier) {
    var tabsViewCollapsed by remember{mutableStateOf(true)}
    if (tabsLines.size != 6) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(Color(0xFFF5F5F5), shape = RoundedCornerShape(8.dp))
                .padding(vertical = 12.dp, horizontal = 12.dp)
        ) {
            Text(
                text = "Error: Guitar tabs must have exactly 6 strings (found ${tabsLines.size})",
                fontSize = 12.sp,
                color = Color(0xFFCC0000),
                modifier = Modifier.padding(8.dp)
            )
        }
        return
    }

    val fretsByPosition = mutableMapOf<Int, MutableList<Pair<Int, Char>>>()

    tabsLines.forEachIndexed { lineIndex, line ->
        line.withIndex().forEach { (charPos, fret) ->
            if (fret != ' ' && fret != '-') {
                fretsByPosition.getOrPut(charPos) { mutableListOf() }.add(lineIndex to fret)
            }
        }
    }

    val chordBlocks = identifyChordBlocks(fretsByPosition)
    val scrollState = rememberScrollState()
    val maxLineWidth = maxOf(tabsLines.maxOfOrNull { it.length } ?: 0, 1) * 24



    Column(modifier=Modifier.fillMaxWidth().padding(0.dp, 6.dp)) {
        val botRound = if (tabsViewCollapsed) 6.dp else 0.dp
        Surface(
            modifier = Modifier.fillMaxWidth().padding(0.dp).clickable {tabsViewCollapsed = !tabsViewCollapsed},
            shape = RoundedCornerShape(6.dp, 6.dp, botRound, botRound),
            color=Color(0xFF8888CC),
        ) {
            Text(tabName, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
        }

    if (!tabsViewCollapsed) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFCCCCFF), shape = RoundedCornerShape(0.dp, 0.dp, 6.dp, 6.dp))
                .padding(0.dp)
        ) {
            Box(
                modifier = Modifier.horizontalScroll(scrollState)
                    .padding(vertical = 12.dp, horizontal = 12.dp)
            ) {
                Column {
                    if (chordBlocks.isNotEmpty()) {
                        Box(
                            modifier = Modifier.height(48.dp)
                        ) {
                            chordBlocks.forEach { block ->
                                if (block.chordName != null) {
                                    val startPosPx = (block.positions.minOrNull()!! * 24).dp

                                    Box(
                                        modifier = Modifier
                                            .width(20.dp)
                                            .height(48.dp)
                                            .absoluteOffset(x = startPosPx),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Text(
                                            text = prepareChord(block.chordName),
                                            fontSize = 11.sp,
                                            color = Color(0xFF0066CC),
                                            fontFamily = FontFamily.Monospace,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip,
                                            modifier = Modifier
                                                .width(20.dp)
                                                .background(
                                                    Color(0xFFB1C2FF),
                                                    shape = RoundedCornerShape(
                                                        6.dp,
                                                        6.dp,
                                                        0.dp,
                                                        0.dp
                                                    )
                                                )
                                                .graphicsLayer(rotationZ = -90f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    tabsLines.forEach { line ->
                        TabsStringLine(line, fretsByPosition, maxLineWidth)
                    }
                }

                fretsByPosition.forEach { (charPos, fretsAtPos) ->
                    if (fretsAtPos.size > 1) {
                        val offsetDp = (charPos * 24).dp
                        val firstLineIndex = fretsAtPos.minOf { it.first }
                        val lastLineIndex = fretsAtPos.maxOf { it.first }
                        val heightDp = 24.dp + ((lastLineIndex - firstLineIndex) * 24).dp
                        val topOffsetDp = if (chordBlocks.isNotEmpty()) {
                            (firstLineIndex * 24 + 48).dp
                        } else {
                            (firstLineIndex * 24).dp
                        }
                        Surface(
                            shape = RoundedCornerShape(0.dp, 0.dp, 6.dp, 6.dp),
                            color = Color(0xFF6B7FE8),
                            modifier = Modifier
                                .width(20.dp)
                                .height(heightDp)
                                .absoluteOffset(x = offsetDp, y = topOffsetDp),
                            shadowElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceEvenly,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                fretsAtPos.forEach { (_, fretChar) ->
                                    Text(
                                        text = fretChar.toString(),
                                        fontSize = 14.sp,
                                        lineHeight = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontFamily = FontFamily.Monospace,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun TabsStringLine(
    line: String,
    fretsByPosition: Map<Int, List<Pair<Int, Char>>> = emptyMap(),
    maxLineWidth: Int = 0
) {
    val hasNotes = line.any { it != ' ' && it != '-' }
    val lineHeight = if (hasNotes) 24.dp else 10.dp
    val lineColor = if (hasNotes) Color(0xFF222222) else Color(0xFFDDDDDD)
    val lineWidth = if (maxLineWidth > 0) maxLineWidth.dp else maxOf((line.length * 24).dp, 1.dp)

    Box(
        modifier = Modifier
            .width(lineWidth)
            .height(lineHeight)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(lineColor)
                .align(Alignment.Center)
        )

        if (hasNotes) {
            line.withIndex().forEach { (charPos, fret) ->
                if (fret == ' ' || fret == '-') { return@forEach }

                val offsetDp = (charPos * 24).dp
                val fretsAtPos = fretsByPosition[charPos] ?: emptyList()
                val isGrouped = fretsAtPos.size > 1

                if (!isGrouped) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF777777),
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.CenterStart)
                            .absoluteOffset(x = offsetDp),
                        shadowElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = fret.toString(),
                                fontSize = 14.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
