package com.mohamadrezalak.pianolaxpartem.core.ui.practice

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
import com.mohamadrezalak.pianolaxpartem.core.practice.KeyVisual
import com.mohamadrezalak.pianolaxpartem.core.util.toFaDigits
import com.mohamadrezalak.pianomusic.NoteNameStyle
import com.mohamadrezalak.pianomusic.NoteNaming

private val WHITE_SEMITONES = intArrayOf(0, 2, 4, 5, 7, 9, 11)
private val BLACK_AFTER_WHITE = intArrayOf(0, 1, 3, 4, 5)

/**
 * کیبورد لمسی برای تمرین و کوییز.
 *
 * تفاوتش با کیبورد صفحهٔ پیانو:
 * - **کلید بعدی هایلایت می‌شود** (حالت «صبر کن تا بزنم») — بدون این، تمرین معنا ندارد.
 * - بازخورد رنگی: سبز = درست، قرمز = اشتباه، برای چند لحظه.
 * - جهت همیشه LTR، مثل بقیهٔ نمایش‌های موسیقی.
 *
 * @param firstNote اولین نت سفید
 * @param octaves تعداد اکتاو
 */
@Composable
fun TapKeyboard(
    firstNote: Int,
    octaves: Int,
    noteStyle: NoteNameStyle,
    keyVisual: (Int) -> KeyVisual,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
) {
    val currentOnTap by rememberUpdatedState(onTap)
    val currentVisual by rememberUpdatedState(keyVisual)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            val whiteCount = octaves * 7
            val whiteWidth = maxWidth / whiteCount
            val blackWidth = whiteWidth * 0.62f
            val blackHeight = maxHeight * 0.62f

            Row(modifier = Modifier.fillMaxSize()) {
                for (index in 0 until whiteCount) {
                    val note = firstNote + (index / 7) * 12 + WHITE_SEMITONES[index % 7]
                    TapWhiteKey(
                        note = note,
                        visual = currentVisual(note),
                        label = if (showLabels) NoteNaming.letterName(note, noteStyle).toFaDigits() else "",
                        onTap = { currentOnTap(note) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }

            for (octave in 0 until octaves) {
                for (degree in BLACK_AFTER_WHITE) {
                    val note = firstNote + octave * 12 + WHITE_SEMITONES[degree] + 1
                    val centerX = whiteWidth * (octave * 7 + degree + 1)
                    TapBlackKey(
                        note = note,
                        visual = currentVisual(note),
                        onTap = { currentOnTap(note) },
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
private fun TapWhiteKey(
    note: Int,
    visual: KeyVisual,
    label: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onTapState by rememberUpdatedState(onTap)
    val background = when (visual) {
        KeyVisual.NEXT -> MaterialTheme.colorScheme.primaryContainer
        KeyVisual.CORRECT -> Color(0xFF8BD98B)
        KeyVisual.WRONG -> Color(0xFFF2A0A0)
        KeyVisual.NORMAL -> Color.White
    }
    Box(
        modifier = modifier
            .background(background, RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
            .border(0.5.dp, Color(0xFF8A8A94), RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
            .pointerInput(note) {
                detectTapGestures(onPress = { onTapState() })
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label,
                color = Color(0xFF33333A),
                fontSize = 9.sp,
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
    }
}

@Composable
private fun TapBlackKey(
    note: Int,
    visual: KeyVisual,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onTapState by rememberUpdatedState(onTap)
    val background = when (visual) {
        KeyVisual.NEXT -> MaterialTheme.colorScheme.primary
        KeyVisual.CORRECT -> Color(0xFF4E9E4E)
        KeyVisual.WRONG -> Color(0xFFA85050)
        KeyVisual.NORMAL -> Color(0xFF1B1B21)
    }
    Box(
        modifier = modifier
            .background(background, RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
            .pointerInput(note) {
                detectTapGestures(onPress = { onTapState() })
            },
    )
}
