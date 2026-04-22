package com.example.guitarmate.chords

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
                            ChordDiagramView(voicings[previousVoicingIndex], height = 130.dp)
                        }

                        // Front layer - current voicing fading in
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .alpha(revealProgress.value)
                        ) {
                            ChordDiagramView(voicings[currentVoicingIndex], height = 130.dp)
                        }
                    }
                }
            }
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
