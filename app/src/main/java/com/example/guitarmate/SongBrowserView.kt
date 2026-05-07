package com.example.guitarmate

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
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
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

@Composable
fun SongBrowserView(
    songsDir: File,
    onFileOpen: (filename: String, contents: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val songFiles = songsDir.listFiles()
    if (songFiles == null) return


    var files by remember {
        mutableStateOf(songFiles.map { it.name }.sorted())
    }
    var selectedFiles by remember { mutableStateOf(setOf<String>()) }
    var showNewSongDialog by remember { mutableStateOf(false) }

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
                .padding(12.dp),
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
                            } else if (selectedFiles.isNotEmpty()) {
                                selectedFiles = selectedFiles + filename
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

        // Bottom bar with buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Nothing selected: Allow creating new songs
            if (selectedFiles.isEmpty()) {
                Button(
                    onClick = { showNewSongDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("New Song")
                }
            // Context menu when files are selected
            } else {
                Button(
                    onClick = {
                        //if (selectedFiles.size == 1) {
                            exportSongs(context, songsDir, selectedFiles.toList())
                        //}
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Export")
                }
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
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Delete")
                }
            }
        }
    }

    if (showNewSongDialog) {
        NewSongDialog(
            songsDir = songsDir,
            onDismiss = { showNewSongDialog = false },
            onSongCreated = { filename, contents ->
                files = songsDir.listFiles()?.map { it.name }?.sorted() ?: emptyList()
                onFileOpen(filename, contents)
                showNewSongDialog = false
            }
        )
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

@Composable
private fun NewSongDialog(
    songsDir: File,
    onDismiss: () -> Unit,
    onSongCreated: (filename: String, contents: String) -> Unit
) {
    var songName by remember { mutableStateOf("") }
    var artistName by remember { mutableStateOf("") }
    var isVisible by remember { mutableStateOf(true) }
    val artistFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val scrimAlpha by animateFloatAsState(if (isVisible) 1f else 0f, label = "scrimAlpha")
    val offsetY by animateDpAsState(if (isVisible) 0.dp else 100.dp, label = "offsetY")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f * scrimAlpha))
            .clickable(enabled = isVisible) {
                isVisible = false
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .offset(y = offsetY)
                .pointerInput(Unit) {
                    detectTapGestures { }
                },
            color = Color.White,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Create New Song",
                    fontSize = 18.sp,
                    color = Color(0xFF333333)
                )

                Column {
                    Text(
                        text = "Song Name",
                        fontSize = 12.sp,
                        color = Color(0xFF888888),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    BasicTextField(
                        value = songName,
                        onValueChange = { songName = it },
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = Color(0xFF333333)
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onNext = { artistFocusRequester.requestFocus() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF5F5F5), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    )
                }

                Column {
                    Text(
                        text = "Artist Name",
                        fontSize = 12.sp,
                        color = Color(0xFF888888),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    BasicTextField(
                        value = artistName,
                        onValueChange = { artistName = it },
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = Color(0xFF333333)
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { keyboardController?.hide() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(artistFocusRequester)
                            .background(Color(0xFFF5F5F5), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            isVisible = false
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (songName.isNotBlank()) {
                                val baseFilename = songName
                                    .replace(Regex("[^A-Za-z0-9 _-]"), "")
                                    .trim()
                                    .replace(" ", "_")
                                var filename = "$baseFilename.gmd"
                                var counter = 1
                                while (File(songsDir, filename).exists()) {
                                    filename = baseFilename + "_" + counter + ".gmd"
                                    counter++
                                }

                                val contents = buildString {
                                    appendLine("#name $songName")
                                    appendLine("#artist $artistName")
                                    appendLine("#capo 0")
                                }

                                try {
                                    File(songsDir, filename).writeBytes(contents.toByteArray())
                                    onSongCreated(filename, contents)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        enabled = songName.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Create")
                    }
                }
            }
        }
    }

    LaunchedEffect(isVisible) {
        if (!isVisible) {
            onDismiss()
        }
    }
}

private fun exportSongs(
    context: android.content.Context,
    songsDir: File,
    filenames: List<String>
) {
    try {
        val uris: List<Uri> = filenames
            .map {it -> File(songsDir, it)}
            .filter { it.exists() }
            .map { FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                it
            ) }

        if (uris.isEmpty()) return

        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "text/plain"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            putExtra(Intent.EXTRA_SUBJECT, "Songs")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val shareIntent = Intent.createChooser(intent, "Share songs")
        context.startActivity(shareIntent)

    } catch (e: Exception) {
        e.printStackTrace()
    }
}