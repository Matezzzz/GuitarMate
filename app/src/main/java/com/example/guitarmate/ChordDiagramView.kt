package com.example.guitarmate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ChordDiagramView(voicing: List<Int>) {
    val diagramWidth = 200.dp
    val diagramHeight = 250.dp
    val stringCount = 6
    val fretCount = 5

    // Calculate offset: minimum fret number if no open strings
    val playedFrets = voicing.filter { it > 0 }
    val hasOpenString = voicing.contains(0)
    val offset = if (hasOpenString || playedFrets.isEmpty()) 0 else playedFrets.minOrNull() ?: 0

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // Chord diagram canvas
        Row {
            Box(
                modifier = Modifier.size(diagramWidth, diagramHeight),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(diagramWidth, diagramHeight)) {
                    val canvasWidth = size.width
                    val canvasHeight = size.height

                    val padding = 10f
                    val diagramWidth = canvasWidth - 2 * padding
                    val diagramHeight = canvasHeight - 2 * padding

                    val stringSpacing = diagramWidth / (stringCount - 1)
                    val fretSpacing = diagramHeight / fretCount

                    val nutThickness = 12f
                    val lineThickness = 6f
                    val circleRadius = 33f

                    // Draw nut (top line, thicker)
                    drawLine(
                        color = Color.Black,
                        start = Offset(padding, padding),
                        end = Offset(padding + diagramWidth, padding),
                        strokeWidth = nutThickness
                    )

                    // Draw fret lines
                    for (i in 1..fretCount) {
                        val y = padding + i * fretSpacing
                        drawLine(
                            color = Color.Black,
                            start = Offset(padding, y),
                            end = Offset(padding + diagramWidth, y),
                            strokeWidth = lineThickness
                        )
                    }

                    // Draw string lines
                    for (string in 0 until stringCount) {
                        val x = padding + string * stringSpacing
                        drawLine(
                            color = Color.Black,
                            start = Offset(x, padding),
                            end = Offset(x, padding + diagramHeight),
                            strokeWidth = lineThickness
                        )
                    }

                    // Draw note circles
                    for (string in 0 until stringCount) {
                        val x = padding + string * stringSpacing
                        val fret = voicing[string]

                        if (fret > 0) {
                            // Adjust fret position based on offset
                            val adjustedFret = fret - offset
                            if (adjustedFret in 1..fretCount) {
                                val y = padding + (adjustedFret - 0.5f) * fretSpacing
                                drawCircle(
                                    color = Color.Black,
                                    radius = circleRadius,
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }
                }
            }

            // Show offset number to the right if applicable
            if (offset > 0) {
                Text(
                    text = offset.toString(),
                    fontSize = 14.sp,
                    color = Color.Black,
                    modifier = Modifier.width(24.dp).align(Alignment.Top)
                )
            }
        }
    }
}