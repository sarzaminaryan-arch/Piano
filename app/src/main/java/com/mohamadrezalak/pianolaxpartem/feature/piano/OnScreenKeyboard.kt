package com.mohamadrezalak.pianolaxpartem.feature.piano

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohamadrezalak.pianomusic.NoteNameStyle
import com.mohamadrezalak.pianomusic.NoteNaming
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits

private val WHITE_KEY_SEMITONES = intArrayOf(0, 2, 4, 5, 7, 9, 11)

/** کلید سیاه بعد از این کلیدهای سفید (دو، ر، فا، سل، لا) قرار دارد. */
private val WHITE_INDEXES_WITH_BLACK_AFTER = intArrayOf(0, 1, 3, 4, 5)

/**
 * کیبورد روی صفحه با چند اکتاو. چند انگشت همزمان پشتیبانی می‌شود.
 * جهت کیبورد همیشه چپ‌به‌راست است (نت‌های بم سمت چپ)، حتی در اپ راست‌به‌چپ.
 *
 * @param firstNote شمارهٔ MIDI اولین کلید سفید (باید یک «دو» باشد).
 */
@Composable
fun OnScreenKeyboard(
    firstNote: Int,
    octaves: Int,
    activeNotes: Set<Int>,
    noteNameStyle: NoteNameStyle,
    onNoteOn: (Int) -> Unit,
    onNoteOff: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnNoteOn by rememberUpdatedState(onNoteOn)
    val currentOnNoteOff by rememberUpdatedState(onNoteOff)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .height(210.dp),
        ) {
            val whiteCount = octaves * 7
            val whiteWidth = maxWidth / whiteCount
            val blackWidth = whiteWidth * 0.62f
            val blackHeight = maxHeight * 0.6f

            Row(modifier = Modifier.fillMaxSize()) {
                for (index in 0 until whiteCount) {
                    val note = firstNote + (index / 7) * 12 + WHITE_KEY_SEMITONES[index % 7]
                    WhiteKey(
                        note = note,
                        pressed = note in activeNotes,
                        label = NoteNaming.letterName(note, noteNameStyle).toFaDigits(),
                        onDown = { currentOnNoteOn(note) },
                        onUp = { currentOnNoteOff(note) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }

            for (octave in 0 until octaves) {
                for (degree in WHITE_INDEXES_WITH_BLACK_AFTER) {
                    val note = firstNote + octave * 12 + WHITE_KEY_SEMITONES[degree] + 1
                    val centerX = whiteWidth * (octave * 7 + degree + 1)
                    BlackKey(
                        note = note,
                        pressed = note in activeNotes,
                        onDown = { currentOnNoteOn(note) },
                        onUp = { currentOnNoteOff(note) },
                        modifier = Modifier
                            .offset(x = centerX - blackWidth / 2)
                            .width(blackWidth)
                            .height(blackHeight),
                    )
                }
            }
        }
    }
}

@Composable
private fun WhiteKey(
    note: Int,
    pressed: Boolean,
    label: String,
    onDown: () -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onDownState by rememberUpdatedState(onDown)
    val onUpState by rememberUpdatedState(onUp)
    val background = if (pressed) MaterialTheme.colorScheme.primaryContainer else Color.White

    Box(
        modifier = modifier
            .background(background, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
            .border(0.5.dp, Color(0xFF8A8A94), RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
            .pointerInput(note) {
                detectTapGestures(
                    onPress = {
                        onDownState()
                        try {
                            tryAwaitRelease()
                        } finally {
                            onUpState()
                        }
                    },
                )
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            text = label,
            color = Color(0xFF33333A),
            fontSize = 10.sp,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}

@Composable
private fun BlackKey(
    note: Int,
    pressed: Boolean,
    onDown: () -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onDownState by rememberUpdatedState(onDown)
    val onUpState by rememberUpdatedState(onUp)
    val background = if (pressed) MaterialTheme.colorScheme.primary else Color(0xFF1B1B21)

    Box(
        modifier = modifier
            .background(background, RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
            .pointerInput(note) {
                detectTapGestures(
                    onPress = {
                        onDownState()
                        try {
                            tryAwaitRelease()
                        } finally {
                            onUpState()
                        }
                    },
                )
            },
    )
}
