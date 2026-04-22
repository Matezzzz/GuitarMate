package com.example.guitarmate

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun SongBrowserView(
    songsDir: File,
    onFileOpen: (filename: String, contents: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val songFiles = songsDir.listFiles()
    if (songFiles == null) return


    var files by remember {
        mutableStateOf(songFiles.map { it.name }.sorted())
    }
    var selectedFiles by remember { mutableStateOf(setOf<String>()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(12.dp, 40.dp, 12.dp, 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Songs",
                fontSize = 24.sp,
                color = Color(0xFF333333)
            )
        }

        // File list
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
        ) {
            if (files.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No songs found",
                        fontSize = 14.sp,
                        color = Color(0xFF888888)
                    )
                }
            } else {
                files.forEach { filename ->
                    SongBrowserItem(
                        filename = filename,
                        songsDir = songsDir,
                        isSelected = selectedFiles.contains(filename),
                        onLongPress = {
                            selectedFiles = selectedFiles + filename
                        },
                        onClick = {
                            if (selectedFiles.contains(filename)) {
                                selectedFiles = selectedFiles - filename
                            } else {
                                try {
                                    val contents = File(songsDir, filename).readBytes().decodeToString()
                                    onFileOpen(filename, contents)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }
                    )
                }
            }
        }

        // Bottom bar with delete button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    selectedFiles.forEach { filename ->
                        try {
                            File(songsDir, filename).delete()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                    files = songsDir.listFiles()?.map { it.name }?.sorted() ?: emptyList()
                    selectedFiles = emptySet()
                },
                enabled = selectedFiles.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Delete selected")
            }
        }
    }
}

@Composable
private fun SongBrowserItem(
    filename: String,
    songsDir: File,
    isSelected: Boolean,
    onLongPress: () -> Unit,
    onClick: () -> Unit
) {
    val shakeOffset = remember { Animatable(0f) }
    var displayText by remember { mutableStateOf(filename) }

    LaunchedEffect(filename) {
        try {
            val contents = File(songsDir, filename).readBytes().decodeToString()
            val metadata = extractMetadata(contents)
            displayText = if (metadata.name.isNotEmpty()) {
                if (metadata.artist.isNotEmpty()) {
                    "${metadata.name} (${metadata.artist})"
                } else {
                    metadata.name
                }
            } else {
                filename
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    LaunchedEffect(isSelected) {
        if (isSelected) {
            shakeOffset.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(100, easing = EaseInOut),
                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                )
            )
        } else {
            shakeOffset.stop()
            shakeOffset.snapTo(0f)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .offset(x = ((shakeOffset.value - 0.5f) * 6).dp)
            .background(
                if (isSelected) Color(0xFFE3F2FD) else Color(0xFFF5F5F5),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = { onLongPress() },
                    onTap = { onClick() }
                )
            }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = displayText,
            fontSize = 14.sp,
            color = Color(0xFF333333),
            modifier = Modifier.weight(1f)
        )
    }
}
