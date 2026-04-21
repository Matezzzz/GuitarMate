# CLAUDE.md

This is an android studio Kotlin application using Compose. Most of the functionality is present in the @app/src/main/java/com/example/MainActivity.kt file.


## Main UI Composables

| Function | Purpose |
|----------|---------|
| `PresentActivity()` | Root UI managing editor/preview modes, file I/O, and metadata display |
| `FileContentsEditView()` | Raw text display (monospace, 12sp) |
| `FileContentsPreviewView()` | Formatted lyrics, chords, and tabs |
| `RenderLineWithChords()` | Renders lyric lines with chord notation; applies superscript to "7" |
| `TabsPreviewView()` | Guitar tab visualization |
| `TabsStringLine()` | Individual tab line with fret numbers |

## Helper Functions

| Function | Purpose |
|----------|---------|
| `extractMetadata()` | Extracts name/artist from `#Name:` and `#Artist:` headers |
| `formatChordWithSuperscript()` | Converts "7" at end of chords to superscript (e.g., A7 → A⁷) |

## Data Classes

| Class | Fields |
|-------|--------|
| `SongMetadata` | `name: String`, `artist: String` |

## File Management
- Songs stored in: `context.filesDir/Songs/`


After you finish making a change, do not test it - instead, rely on the user to give you feedback on your work.


Each time a larger feature is finished, ask the user whether it works. If yes, ask if he wants to add it as a git commit. If yes is answered, generate a valid commit message, then commit it and push to remote.
