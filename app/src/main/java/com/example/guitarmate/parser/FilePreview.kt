package com.example.guitarmate.parser

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.guitarmate.RenderLineWithChords
import com.example.guitarmate.TabsPreviewView


@Composable
fun ParsedGuitarFilePreview(
    contents: GuitarFileParsing.ParsedContents,
    modifier: Modifier = Modifier,
    onChordClick: (String) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        contents.elements.forEach { element ->
            when (element) {
                is GuitarFileParsing.ContentElement.TabBlock -> {
                    if (!element.isTemplate)
                        TabsPreviewView(element.lines)
                }
                is GuitarFileParsing.ContentElement.HeaderLine -> {
                    Text(
                        text=element.header,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                is GuitarFileParsing.ContentElement.TextLine -> {
                    RenderLineWithChords(element.text, onChordClick)
                }
                is GuitarFileParsing.ContentElement.BlankLine -> {
                    Text(
                        text=" ",
                        fontSize=12.sp
                    )
                }
                is GuitarFileParsing.ContentElement.Error -> {
                    Text(
                        text = "Error: ${element.message}",
                        fontSize = 12.sp,
                        color = Color.Red,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                else -> {}
            }
        }
    }
}







