# CLAUDE.md

An Android Studio Kotlin application using Compose for guitar songwriting and chord visualization. The app allows users to edit song files with lyrics and chords, preview them with interactive chord diagrams, and view guitar tablature.

## Architecture

**Root Composable:** `PresentActivity()` in MainActivity.kt
- Manages editor/preview mode toggle
- Handles file I/O from `context.filesDir/Songs/`
- Displays metadata (song name, artist)
- Shows chord browser modal when chord is clicked

## Main UI Components

| File | Component | Purpose |
|------|-----------|---------|
| **SongFileEditView.kt** | `FileContentsEditView()` | Raw text editor with monospace font (12sp) |
| **SongFilePreviewView.kt** | `FileContentsPreviewView()` | Renders lyrics with inline chords and tabs |
| | `RenderLineWithChords()` | Parses `[chord]` notation, renders clickable chords |
| **TabsView.kt** | `TabsPreviewView()` | Container for guitar tab strings |
| | `TabsStringLine()` | Individual fretted line with circle markers |
| **chords/ChordBrowserView.kt** | `ChordBrowserSheet()` | Modal dialog showing chord voicings with fade animation |
| | `prepareChord()` | Converts trailing "7" to superscript (e.g., A7 → A⁷) |
| **chords/ChordDiagramView.kt** | `ChordDiagramView()` | Renders interactive fretboard diagram |
| | `calculateFingerAssignments()` | Maps voicing notes to finger positions |

## Chord System

**File:** `chords/ChordDatabase.kt`

Provides chord theory calculations:
- `noteOffset(note)` — converts note name to semitone offset (C=0, B=11)
- `majorChordOffsets(rootNote)` — returns [root, major3rd, perfect5th]
- `minorChordOffsets(rootNote)` — returns [root, minor3rd, perfect5th]
- `seventhChordOffsets(rootNote)` — returns [root, major3rd, perfect5th, minor7th]
- `parseChord(chord)` — returns list of voicing fingerings for a chord name

## File Format

Songs use plaintext format stored in `context.filesDir/Songs/`:

```
#Name:Song Title
#Artist:Artist Name
#
[D] Lyric line with chords
[G] Another line [A7] here
#
```
Guitar tabs use markdown code blocks:
```
```
-   0  0  0  0
-  2  2  2  2 320
- 4  2  0  2     2
```
```
Lines starting with `#` are metadata/comments and hidden in preview.

## Data Classes

| Class | Fields |
|-------|--------|
| `SongMetadata` | `name: String`, `artist: String` |

## Helper Functions

| Function | Location | Purpose |
|----------|----------|---------|
| `extractMetadata(fileContents)` | MainActivity.kt | Parses #Name: and #Artist: headers |
| `prepareChord(chord)` | ChordBrowserView.kt | Converts "7" suffix to superscript |

## Workflow Notes

- After finishing a feature, do not test it — rely on user feedback.
- Git commit after each feature is finished
