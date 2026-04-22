package com.example.guitarmate

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import com.example.guitarmate.ui.theme.GuitarMateTheme
import com.example.guitarmate.ui.theme.Purple40
import androidx.core.graphics.toColorInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

data class SongMetadata(
    val name: String = "",
    val artist: String = ""
)

fun extractMetadata(fileContents: String): SongMetadata {
    var name = ""
    var artist = ""
    fileContents.split("\n").forEach { line ->
        when {
            line.startsWith("#Name:") -> name = line.substringAfter("#Name:").trim()
            line.startsWith("#Artist:") -> artist = line.substringAfter("#Artist:").trim()
        }
    }
    return SongMetadata(name, artist)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GuitarMateTheme {
                PresentActivity(inPreviewModeDefault = true)//,
                    //modifier = Modifier.padding(innerPadding), true
                //)
//                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
//
//                }
            }
        }
    }
}


@Composable
@Preview(name="Edit")
fun EditPreview(){
    PresentActivity(inPreviewModeDefault = false)
}

@Composable
@Preview(name="Preview")
fun PreviewModePreview(){
    PresentActivity(inPreviewModeDefault = true)
}


@Composable
fun PresentActivity(modifier: Modifier = Modifier, inPreviewModeDefault: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Set the status bar color
            window.statusBarColor = Color.Transparent.toArgb()

            // Control whether icons are light or dark
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
        }
    }


    val context = LocalContext.current
    val (songsDir, isInPreview) = remember {
        try {
            val dir = java.io.File(context.filesDir, "Songs").apply {
                if (!exists()) mkdirs()
            }
            Pair(dir, false)
        } catch (_: Exception) {
            Pair(null, true)
        }
    }


    var isPreviewMode by remember { mutableStateOf(inPreviewModeDefault) }
    var selectedChord by remember { mutableStateOf<String?>(null) }

    var filename by remember { mutableStateOf("example_file.gmd") }
    var fileContents by remember { mutableStateOf("""
#Name:Here Comes The Sun
#Artist:Beatles
#
[D] Here comes the sun, doo doo doo doo
[G] Here comes the sun, [A7] and I say,
[D] It's alright
#
```
-   0  0  0  0
-  2  2  2  2 320
- 4  2  0  2     2
-
-
-
```
    """.trimIndent()) }
    var showOpenDialog by remember { mutableStateOf(false) }
    var availableFiles by remember { mutableStateOf(emptyList<String>()) }

    val songMetadata = remember(fileContents) {
        extractMetadata(fileContents)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {

        // Header with filename and metadata
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(12.dp, 12.dp, 12.dp, 0.dp)
        ) {
            Text(
                text = filename,
                fontSize = 14.sp,
                color = Color(0xFF888888)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = songMetadata.name.ifEmpty { "?" },
                    fontSize = 20.sp,
                    color = Color(0xFF333333)
                )
                if (songMetadata.artist.isNotEmpty()) {
                    Text(
                        text = " (${songMetadata.artist})",
                        fontSize = 14.sp,
                        color = Color(0xFF00729D),
                    )
                }
            }
        }



        // File contents - Editor or Preview view
        if (isPreviewMode) {
            FileContentsPreviewView(
                fileContents = fileContents,
                modifier = Modifier.weight(1f),
                onChordClick = { chord -> selectedChord = chord }
            )
        } else {
            FileContentsEditView(fileContents, modifier = Modifier.weight(1f))
        }

        // Buttons row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (!isInPreview && songsDir != null) {
                        availableFiles = songsDir.listFiles()?.map { it.name } ?: emptyList()
                        showOpenDialog = true
                    }
                },
                enabled = !isInPreview,
                modifier = Modifier.weight(1f)
            ) {
                Text("Open")
            }
            Button(
                onClick = { isPreviewMode = !isPreviewMode },
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isPreviewMode) "Edit" else "Preview")
            }
            Button(
                onClick = {
                    if (!isInPreview && songsDir != null) {
                        try {
                            java.io.File(songsDir, filename).writeBytes(fileContents.toByteArray())
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                },
                enabled = !isInPreview,
                modifier = Modifier.weight(1f)
            ) {
                Text("Play")
            }
        }
    }

    // Open file dialog
    if (showOpenDialog && !isInPreview && songsDir != null) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .clickable { showOpenDialog = false },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                color = Color.Black
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Open File",
                        fontSize = 18.sp,
                        color = Color(0xFF333333),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    )
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        if (availableFiles.isEmpty()) {
                            Text("No files found")
                        } else {
                            availableFiles.forEach { file ->
                                Button(
                                    onClick = {
                                        try {
                                            val contents = java.io.File(songsDir, file).readBytes().decodeToString()
                                            filename = file
                                            fileContents = contents
                                            showOpenDialog = false
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(file)
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { showOpenDialog = false },
                        modifier = Modifier
                            .align(Alignment.End)
                            .padding(top = 16.dp)
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }

    // Chord browser sheet
    if (selectedChord != null) {
        ChordBrowserSheet(
            chord = selectedChord!!,
            onDismiss = { selectedChord = null }
        )
    }
}


@Composable
fun FileContentsEditView(fileContents: String, modifier: Modifier = Modifier){
    Text(
        text = fileContents,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        color = Color(0xFF555555),
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(Color.White)
            .padding(12.dp, 0.dp)
            .verticalScroll(rememberScrollState())
    )
}

@Composable
fun FileContentsPreviewView(
    fileContents: String,
    modifier: Modifier = Modifier,
    onChordClick: (String) -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        val lines = fileContents.split("\n")
        var i = 0

        while (i < lines.size) {
            val line = lines[i]
            when {
                line.startsWith("#") -> {}
                line.trim() == "```" -> {
                    i++
                    val tabsLines = mutableListOf<String>()
                    while (i < lines.size && lines[i].trim() != "```") {
                        if (lines[i].startsWith("-")) {
                            tabsLines.add(lines[i])
                        }
                        i++
                    }
                    if (tabsLines.isNotEmpty()) {
                        TabsPreviewView(tabsLines)
                    }
                    i--
                }
                line.isBlank() -> {
                    Text("", modifier = Modifier.padding(vertical = 4.dp))
                }
                else -> {
                    RenderLineWithChords(line, onChordClick = onChordClick)
                }
            }
            i++
        }
    }
}

fun prepareChord(chord: String): String {
    return if (chord.endsWith("7")) {
        chord.dropLast(1) + "⁷"
    } else {
        chord
    }
}

@Composable
fun RenderLineWithChords(line: String, onChordClick: (String) -> Unit = {}) {
    val chordPattern = Regex("\\[([^]]+)]")

    Column(modifier = Modifier.padding(vertical = 2.dp)) {
        val parts = mutableListOf<Pair<String, Boolean>>()
        var lastEnd = 0

        chordPattern.findAll(line).forEach { match ->
            if (match.range.first > lastEnd) {
                parts.add(Pair(line.substring(lastEnd, match.range.first), false))
            }
            parts.add(Pair(match.groupValues[1], true))
            lastEnd = match.range.last + 1
        }

        if (lastEnd < line.length) {
            parts.add(Pair(line.substring(lastEnd), false))
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            parts.forEach { (text, isChord) ->
                if (isChord) {
                    Text(
                        text = prepareChord(text),
                        fontSize = 13.sp,
                        color = Color(0xFF0066CC),
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .background(Color(0xFFE8F0FF), shape = androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .clickable { onChordClick(text) }
                    )
                } else {
                    Text(
                        text = text,
                        fontSize = 14.sp,
                        color = Color(0xFF555555)
                    )
                }
            }
        }
    }
}

@Composable
fun ChordBrowserSheet(chord: String, onDismiss: () -> Unit) {
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
    }


    val dialogAppearDuration = 300

    val scrimAlpha = animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(dialogAppearDuration)
    )

    val offsetY = animateDpAsState(
        targetValue = if (isVisible) 0.dp else 100.dp,
        animationSpec = tween(dialogAppearDuration)
    )

    val dialogAlpha = animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(dialogAppearDuration)
    )

    LaunchedEffect(isVisible) {
        if (!isVisible) {
            delay(300)
            onDismiss()
        }
    }

    fun handleDismiss() {
        isVisible = false
    }

    val voicings = try {
        ChordDatabase.parseChord(chord)
    } catch (_: Exception) {
        emptyList()
    }

    var currentVoicingIndex by remember { mutableIntStateOf(0) }
    var previousVoicingIndex by remember { mutableIntStateOf(0) }
    val revealProgress = remember { Animatable(1.0f) }

    fun isAnimating() : Boolean {return revealProgress.isRunning}

    val coroutineScope = rememberCoroutineScope()


    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f * scrimAlpha.value))
            .clickable { handleDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .offset(y = offsetY.value)
                .alpha(dialogAlpha.value),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            color = Color.Black
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = prepareChord(chord),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )

                if (voicings.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val previousButtonEnabled = currentVoicingIndex > 0 && !isAnimating()
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    if (previousButtonEnabled) {
                                        previousVoicingIndex = currentVoicingIndex
                                        currentVoicingIndex--
                                        revealProgress.snapTo(0f)
                                        revealProgress.animateTo(1f, animationSpec = tween(durationMillis=500, easing= LinearEasing))
                                    }
                                }
                            },
                            enabled = previousButtonEnabled,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous voicing",
                                tint = if (previousButtonEnabled) Color.White else Color(0xFF666666)
                            )
                        }

                        Text(
                            text = "${currentVoicingIndex + 1}/${voicings.size}",
                            fontSize = 14.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )

                        val nextButtonEnabled = currentVoicingIndex < voicings.size - 1 && !isAnimating()
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    if (nextButtonEnabled) {
                                        previousVoicingIndex = currentVoicingIndex
                                        currentVoicingIndex++
                                        revealProgress.snapTo(0f)
                                        revealProgress.animateTo(1f, animationSpec = tween(durationMillis=500, easing= LinearEasing))
                                    }
                                }

                            },
                            enabled = nextButtonEnabled,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Next voicing",
                                tint = if (nextButtonEnabled) Color.White else Color(0xFF666666)
                            )
                        }
                    }

                    androidx.compose.foundation.layout.Box {
                        // Back layer - previous voicing fading out
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .alpha(1f - revealProgress.value)
                        ) {
                            ChordDiagramView(voicings[previousVoicingIndex], height=130.dp)
                        }

                        // Front layer - current voicing fading in
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .alpha(revealProgress.value)
                        ) {
                            ChordDiagramView(voicings[currentVoicingIndex], height=130.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabsPreviewView(tabsLines: List<String>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        tabsLines.forEach { line ->
            TabsStringLine(line)
        }
    }
}

@Composable
fun TabsStringLine(line: String) {
    val cleanLine = line.removePrefix("-")
    val hasNotes = cleanLine.any { it != ' ' }
    val lineHeight = if (hasNotes) 24.dp else 10.dp
    val lineColor = if (hasNotes) Color(0xFF222222) else Color(0xFFDDDDDD)

    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(lineHeight)
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(lineColor)
                .align(Alignment.Center)
        )

        if (hasNotes) {
            cleanLine.withIndex().forEach { (charPos, fret) ->
                if (fret == ' ') { return@forEach }

                val offsetDp = (charPos * 20).dp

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
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = fret.toString(),
                            fontSize = 9.sp,
                            color = Color.White,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}