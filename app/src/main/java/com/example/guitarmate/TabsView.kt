package com.example.guitarmate

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TabsPreviewView(tabsLines: List<String>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFF5F5F5), shape = RoundedCornerShape(8.dp))
            .padding(vertical = 12.dp, horizontal = 12.dp)
            .horizontalScroll(rememberScrollState())
    ) {
        tabsLines.forEach { line ->
            TabsStringLine(line)
        }
    }
}

@Composable
fun TabsStringLine(line: String) {
    val cleanLine = line.removePrefix("-")
    val hasNotes = cleanLine.any { it != ' ' && it != '-' }
    val lineHeight = if (hasNotes) 24.dp else 10.dp
    val lineColor = if (hasNotes) Color(0xFF222222) else Color(0xFFDDDDDD)
    val lineWidth = maxOf((cleanLine.length * 24).dp, 1.dp)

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
            cleanLine.withIndex().forEach { (charPos, fret) ->
                if (fret == ' ' || fret == '-') { return@forEach }

                val offsetDp = (charPos * 24).dp

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF777777),
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.CenterStart)
                        .absoluteOffset(x = offsetDp)
                        ,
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
