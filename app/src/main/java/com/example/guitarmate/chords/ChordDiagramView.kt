package com.example.guitarmate.chords

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.graphics.Paint as AndroidPaint
import com.example.guitarmate.ui.theme.ChordPreviewGridColor
import com.example.guitarmate.ui.theme.ChordPreviewCircleColor
import com.example.guitarmate.ui.theme.ChordPreviewGridMiddleFretsColor
import com.example.guitarmate.ui.theme.ChordPreviewCircleTextColor

fun calculateFingerAssignments(voicing: List<Int>, isBarre: Boolean, minFret: Int): Map<Int, Int> {
    val assignments = mutableMapOf<Int, Int>()

    // Get all played strings with their frets
    val playedStrings = voicing.mapIndexed { idx, fret -> Pair(idx, fret) }.filter { it.second > 0 }

    if (playedStrings.isEmpty()) {
        return assignments
    }

    // Get unique frets used (excluding the barre fret)
    val uniqueFrets = playedStrings.map { it.second }.toSet().sorted()

    var currentFinger = if (isBarre) 2 else 1

    // For each fret in ascending order
    for (fret in uniqueFrets) {
        if (isBarre && fret == minFret) continue

        // Get all strings that use this fret
        val stringsAtFret = playedStrings.filter { it.second == fret }

        // Sort from right to left (highest string index to lowest)
        val sortedStrings = stringsAtFret.sortedBy{ it.first }

        for ((stringIdx, _) in sortedStrings) {
            if (currentFinger <= 4) {
                assignments[stringIdx] = currentFinger
                currentFinger++
            }
        }
    }

    return assignments
}

@Composable
fun ChordDiagramView(voicing: List<Int>, height: Dp = 250.dp) {
    val diagramHeight = height
    val diagramWidth = height * 0.8f
    val stringCount = 6
    val fretCount = 5

    // Calculate offset and detect barre chords
    val playedFrets = voicing.filter { it >= 0 }
    val minFret = playedFrets.minOrNull() ?: 0
    val stringsAtMinFret = voicing.count { it == minFret }
    val isBarre = stringsAtMinFret >= 2 && voicing.size >= 5 && minFret > 0
    val offset = minFret
    val fingerAssignments = calculateFingerAssignments(voicing, isBarre, minFret)

    // Scale factor based on default height of 250dp
    val defaultHeightDp = 250f
    val heightScaleFactor = height.value / defaultHeightDp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(10.dp, 30.dp, 10.dp, 20.dp)
    ) {

        // Chord diagram canvas
        Box(
            modifier = Modifier.size(diagramWidth, diagramHeight),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(diagramWidth, diagramHeight)) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height

                    val padding = 10f * heightScaleFactor
                    val diagramWidth = canvasWidth - 2 * padding
                    val diagramHeight = canvasHeight - 2 * padding

                    val stringSpacing = diagramWidth / (stringCount - 1)
                    val fretSpacing = diagramHeight / fretCount

                    val nutThickness = 12f * heightScaleFactor
                    val lineThickness = 6f * heightScaleFactor
                    val circleRadius = 33f * heightScaleFactor

                    // Draw nut (top line, thicker)
                    drawLine(
                        color = ChordPreviewGridColor,
                        start = Offset(padding, padding),
                        end = Offset(padding + diagramWidth, padding),
                        strokeWidth = nutThickness
                    )

                    // Draw fret lines
                    for (i in 1..fretCount) {
                        val y = padding + i * fretSpacing
                        val fretColor = if (i in 2..4) ChordPreviewGridMiddleFretsColor else ChordPreviewGridColor
                        drawLine(
                            color = fretColor,
                            start = Offset(padding, y),
                            end = Offset(padding + diagramWidth, y),
                            strokeWidth = lineThickness
                        )
                    }

                    // Draw string lines
                    for (string in 0 until stringCount) {
                        val x = padding + string * stringSpacing
                        drawLine(
                            color = ChordPreviewGridColor,
                            start = Offset(x, padding),
                            end = Offset(x, padding + diagramHeight),
                            strokeWidth = lineThickness
                        )
                    }

                    // Draw X and O indicators above strings
                    val indicatorRadius = 25f * heightScaleFactor
                    val indicatorStrokeWidth = 9f * heightScaleFactor
                    for (string in 0 until stringCount) {
                        val x = padding + string * stringSpacing
                        val fret = voicing[string]
                        val indicatorY = padding - 60f * heightScaleFactor

                        when (fret) {
                            -1 -> {
                                val offset = indicatorRadius * 0.7f
                                drawLine(
                                    color = Color.White,
                                    start = Offset(x - offset, indicatorY - offset),
                                    end = Offset(x + offset, indicatorY + offset),
                                    strokeWidth = indicatorStrokeWidth
                                )
                                drawLine(
                                    color = Color.White,
                                    start = Offset(x + offset, indicatorY - offset),
                                    end = Offset(x - offset, indicatorY + offset),
                                    strokeWidth = indicatorStrokeWidth
                                )
                            }
                            0 -> {
                                drawCircle(
                                    color = Color.White,
                                    radius = indicatorRadius,
                                    center = Offset(x, indicatorY),
                                    style = Stroke(width = indicatorStrokeWidth)
                                )
                            }
                        }
                    }

                    // Draw barre rectangle if applicable
                    if (isBarre) {

                        val barreStrings = voicing.mapIndexed { idx, fret -> if (fret == minFret) idx else -1 }.filter { it >= 0 }
                        if (barreStrings.isNotEmpty()) {
                            val leftStringIdx = barreStrings.first()
                            val rightStringIdx = barreStrings.last()
                            val leftStringX = padding + leftStringIdx * stringSpacing
                            val rightStringX = padding + rightStringIdx * stringSpacing
                            val horizontalPadding = 40f * heightScaleFactor

                            val fretTopY = padding
                            val fretBottomY = padding + fretSpacing
                            val barreY = (fretTopY + fretBottomY) / 2
                            val barreHeight = circleRadius * 2 * 0.85f
                            val cornerRadius = barreHeight/2

                            drawRoundRect(
                                color = ChordPreviewCircleColor,
                                topLeft = Offset(leftStringX - horizontalPadding, barreY - barreHeight / 2),
                                size = Size(rightStringX - leftStringX + horizontalPadding * 2, barreHeight),
                                cornerRadius = CornerRadius(cornerRadius)
                            )
                        }

                    }

                    // Draw note circles
                    for (string in 0 until stringCount) {
                        val x = padding + string * stringSpacing
                        val fret = voicing[string]

                        if (fret > 0) {
                            // Adjust fret position based on offset
                            val adjustedFret = fret - offset + (if (isBarre) 1 else 0)
                            if (adjustedFret in 1..fretCount) {
                                val isBarreString = isBarre && fret == minFret
                                if (!isBarreString) {
                                    val y = padding + (adjustedFret - 0.5f) * fretSpacing
                                    drawCircle(
                                        color = ChordPreviewCircleColor,
                                        radius = circleRadius,
                                        center = Offset(x, y)
                                    )

                                    // Draw finger number inside the circle
                                    val fingerNum = fingerAssignments[string]
                                    if (fingerNum != null) {
                                        drawIntoCanvas { canvas ->
                                            val paint = AndroidPaint().apply {
                                                color = ChordPreviewCircleTextColor.toArgb()
                                                textSize = 50f * heightScaleFactor
                                                textAlign = AndroidPaint.Align.CENTER
                                                isAntiAlias = true
                                                isFakeBoldText = true
                                            }
                                            canvas.nativeCanvas.drawText(
                                                fingerNum.toString(),
                                                x,
                                                y + 18f * heightScaleFactor,
                                                paint
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Draw offset indicator in the first row
                    if (offset > 0) {
                        if (isBarre) {
                            // Show offset inside the barre rectangle at the right end
                            val barreStrings = voicing.mapIndexed { idx, fret -> if (fret == minFret) idx else -1 }.filter { it >= 0 }
                            if (barreStrings.isNotEmpty() && offset != 1) {
                                val rightStringIdx = barreStrings.last()
                                val rightStringX = padding + rightStringIdx * stringSpacing
                                val horizontalPadding = 40f * heightScaleFactor
                                val offsetX = rightStringX + horizontalPadding - 50f * heightScaleFactor

                                val fretTopY = padding
                                val fretBottomY = padding + fretSpacing
                                val offsetY = (fretTopY + fretBottomY) / 2

                                drawIntoCanvas { canvas ->
                                    val paint = AndroidPaint().apply {
                                        color = ChordPreviewCircleTextColor.toArgb()
                                        textSize = 60f * heightScaleFactor
                                        textAlign = AndroidPaint.Align.CENTER
                                        isAntiAlias = true
                                        isFakeBoldText = true
                                    }
                                    canvas.nativeCanvas.drawText(
                                        offset.toString(),
                                        offsetX,
                                        offsetY + 20f * heightScaleFactor,
                                        paint
                                    )
                                }
                            }
                        } else {
                            // Show offset in first fret row in a cell that doesn't neighbor any circles
                            val adjustedFret = 1
                            val fretTopY = padding
                            val fretBottomY = padding + adjustedFret * fretSpacing
                            val offsetY = (fretTopY + fretBottomY) / 2

                            // Find which strings have circles in the first fret
                            val stringsWithCirclesInFirstFret = (0 until stringCount).filter { string ->
                                val fret = voicing[string]
                                fret > 0 && (fret - offset) == 0
                            }.toSet()

                            // Find a cell that doesn't neighbor any circles
                            var offsetStringIdx = -1
                            for (string in 0 until stringCount-1) {
                                val hasCircleLeft = string in stringsWithCirclesInFirstFret
                                val hasCircleRight = (string + 1) in stringsWithCirclesInFirstFret

                                if (!hasCircleLeft && !hasCircleRight) {
                                    offsetStringIdx = string
                                }
                            }

                            if (offsetStringIdx >= 0 && offset != 1) {
                                val offsetX = offsetStringIdx * stringSpacing

                                drawIntoCanvas { canvas ->
                                    val paint = AndroidPaint().apply {
                                        color = Color.White.toArgb()
                                        textSize = 50f * heightScaleFactor
                                        textAlign = AndroidPaint.Align.CENTER
                                        isAntiAlias = true
                                        isFakeBoldText = true
                                    }
                                    canvas.nativeCanvas.drawText(
                                        offset.toString(),
                                        offsetX+fretSpacing/2,
                                        offsetY + 16f * heightScaleFactor,
                                        paint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
