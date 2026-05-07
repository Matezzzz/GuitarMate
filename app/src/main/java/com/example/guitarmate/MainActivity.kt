package com.example.guitarmate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.guitarmate.chords.ChordBrowserSheet
import com.example.guitarmate.parser.GuitarFileParsing
import com.example.guitarmate.ui.theme.GuitarMateTheme

sealed class Screen {
    object Browser : Screen()
    data class Editor(val filename: String, val contents: String) : Screen()
}

data class SongMetadata(
    val name: String = "",
    val artist: String = "",
    val capo: Int? = null
)

fun extractMetadata(fileContents: String): SongMetadata {
    val contents = GuitarFileParsing.parseContents(fileContents, false, metadataOnly = true).elements

    var name = ""
    var artist = ""
    var capo: Int? = null
    contents.forEach {
        when (it){
            is GuitarFileParsing.ContentElement.NameLine -> name = it.name
            is GuitarFileParsing.ContentElement.AuthorLine -> artist = it.author
            is GuitarFileParsing.ContentElement.CapoLine -> capo = it.capo
            else -> {}
        }
    }
    return SongMetadata(name, artist, capo)
}

fun getOrdinalSuffix(num: Int): String {
    return when {
        num % 100 in 11..13 -> "${num}th"
        num % 10 == 1 -> "${num}st"
        num % 10 == 2 -> "${num}nd"
        num % 10 == 3 -> "${num}rd"
        else -> "${num}th"
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GuitarMateTheme {
                Scaffold(Modifier.fillMaxSize().imePadding()){ innerPadding ->
                    MainApp(Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun MainApp(modifier: Modifier = Modifier) {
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

    var screen by remember { mutableStateOf<Screen>(Screen.Browser) }

    when (screen) {
        is Screen.Browser -> {
            if (!isInPreview && songsDir != null) {
                SongBrowserView(
                    songsDir = songsDir,
                    onFileOpen = { filename, contents ->
                        screen = Screen.Editor(filename, contents)
                    },
                    modifier = modifier
                )
            }
        }
        is Screen.Editor -> {
            val editorScreen = screen as Screen.Editor
            BackHandler {
                screen = Screen.Browser
            }
            PresentActivity(
                filename = editorScreen.filename,
                fileContents = editorScreen.contents,
                onBack = { screen = Screen.Browser },
                onFileContentsChanged = { newContents ->
                    screen = Screen.Editor(editorScreen.filename, newContents)
                },
                onSave = { filename, contents ->
                    if (!isInPreview && songsDir != null) {
                        try {
                            java.io.File(songsDir, filename).writeBytes(contents.toByteArray())
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                },
                modifier = modifier
            )
        }
    }
}


val testFile: String = """
    #name Here Comes The Sun
    #artist Beatles
    #capo 7

    #tab openD
    22-02-20-
    3-3--3--3
    2--------
    0--------
    ---------
    ---------
    #end

    #tab openGA1
    3-0-0---0
    03-32023-
    0---0----
    0---2----
    2---0----
    3--------
    #end

    #tab openGA2
    -20-0
    0--32
    0---0
    0---2
    2---0
    3----
    #end

    ${'$'}openD${'$'}openGA1
    ${'$'}openD${'$'}openGA2

    (Chorus)

    [D]/d Here comes the sun, doo doo doo doo
    [G]/d Here comes the sun, [E7]/d and I say,
    [D]/d It's alright
""".trimIndent()







@Composable
@Preview(name="Edit")
fun EditPreview(){
    PresentActivity(
        filename = "example.gmd",
        fileContents = testFile,
        onBack = {},
        onFileContentsChanged = {},
        onSave = { _, _ -> }
    )
}

@Composable
@Preview(name="Preview")
fun PreviewModePreview(){
    PresentActivity(
        filename = "example.gmd",
        fileContents = testFile,
        onBack = {},
        onFileContentsChanged = {},
        onSave = { _, _ -> }
    )
}


@Composable
fun PresentActivity(
    filename: String,
    fileContents: String,
    onBack: () -> Unit,
    onFileContentsChanged: (String) -> Unit,
    onSave: (filename: String, contents: String) -> Unit,
    modifier: Modifier = Modifier,
    inPreviewModeDefault: Boolean = true
) {
    var isPreviewMode by remember { mutableStateOf(inPreviewModeDefault) }
    var selectedChord by remember { mutableStateOf<String?>(null) }
    var currentContents by remember { mutableStateOf(fileContents) }

    val songMetadata = remember(currentContents) {
        extractMetadata(currentContents)
    }

    DisposableEffect(Unit) {
        onDispose {
            onSave(filename, currentContents)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                onSave(filename, currentContents)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Header with back button, filename and metadata
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF5F5F5))
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = {
                    onSave(filename, currentContents)
                    onBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF333333)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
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
                    if (songMetadata.capo != null) {
                        Text(
                            text = "Capo: ${getOrdinalSuffix(songMetadata.capo)} fret",
                            fontSize = 12.sp,
                            color = Color(0xFF666666)
                        )
                    }
                }
            }
        }

        // File contents - Editor or Preview view
        if (isPreviewMode) {
            FileContentsPreviewView(
                fileContents = currentContents,
                modifier = Modifier.weight(1f),
                onChordClick = { chord -> selectedChord = chord }
            )
        } else {
            FileContentsEditView(
                fileContents = currentContents,
                modifier = Modifier.weight(1f)
            ) { newContent ->
                currentContents = newContent
                onFileContentsChanged(newContent)
            }
        }

        // Buttons row
        Button(
            onClick = {
                onSave(filename, currentContents)
                isPreviewMode = !isPreviewMode
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFADD8E6),
                contentColor = Color.Black
            )
        ) {
            Text(if (isPreviewMode) "Edit" else "Preview")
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


