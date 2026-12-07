package com.mohamadrezalak.pianolaxpartem.core.ui.practice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mohamadrezalak.pianolaxpartem.core.practice.StaffNotation

/**
 * نمایش حامل با کلید سل و یک نت.
 *
 * **جهت حامل همیشه چپ‌به‌راست است (LTR)، حتی در اپ راست‌به‌چپ.** دلیلش فیزیکی است:
 * نت‌های بم سمت چپ و زیر سمت راست‌اند و برعکس کردنش یادگیری را خراب می‌کند — همان
 * تصمیمی که برای کیبورد گرفته شد.
 *
 * @param note نت MIDI برای نمایش (یا `null` برای حامل خالی)
 * @param highlight آیا نت با رنگ برجسته کشیده شود
 */
@Composable
fun StaffView(
    note: Int?,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant
    val noteColor = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(STAFF_HEIGHT),
        ) {
            val spacing = size.height / 12f
            val strokeWidth = spacing * 0.09f
            val left = spacing * 2f
            val right = size.width - spacing
            // پنج خط از بالا به پایین؛ خط اول (پایین) = step 0
            val topLineY = spacing * 3.2f
            for (line in 0 until 5) {
                val y = topLineY + spacing * line * 1.4f
                drawLine(
                    color = lineColor.copy(alpha = 0.75f),
                    start = Offset(left, y),
                    end = Offset(right, y),
                    strokeWidth = strokeWidth,
                )
            }

            // کلید سل: یک «G» تزئینی ساده. از فونت استفاده نمی‌کنیم تا رسم مستقل از فونت باشد.
            drawClef(
                startX = left + spacing * 0.3f,
                topY = topLineY,
                bottomY = topLineY + spacing * 4 * 1.4f,
                color = lineColor,
                strokeWidth = strokeWidth * 1.6f,
            )

            if (note != null) {
                val step = StaffNotation.stepOf(note)
                // step 0 = پایین‌ترین خط؛ هر گام = نیم‌فاصله
                val bottomLineY = topLineY + spacing * 4 * 1.4f
                val y = bottomLineY - (step * spacing * 0.7f)
                val x = left + (right - left) * 0.58f
                val radius = spacing * 0.62f

                // خطوط کمکی
                val below = StaffNotation.ledgerLinesBelow(step)
                for (i in 1..below) {
                    val lineY = bottomLineY + spacing * 1.4f * i
                    drawLine(
                        color = lineColor.copy(alpha = 0.75f),
                        start = Offset(x - radius * 2.2f, lineY),
                        end = Offset(x + radius * 2.2f, lineY),
                        strokeWidth = strokeWidth,
                    )
                }
                val above = StaffNotation.ledgerLinesAbove(step)
                for (i in 1..above) {
                    val lineY = topLineY - spacing * 1.4f * i
                    drawLine(
                        color = lineColor.copy(alpha = 0.75f),
                        start = Offset(x - radius * 2.2f, lineY),
                        end = Offset(x + radius * 2.2f, lineY),
                        strokeWidth = strokeWidth,
                    )
                }

                // سر نت: توپر اگر خط یا فاصله، توخالی برای گرد (اینجا همیشه توپر)
                drawCircle(color = noteColor, radius = radius, center = Offset(x, y))
                if (StaffNotation.isBlack(note)) {
                    // علامت دیز سمت چپ سر نت
                    drawSharp(
                        x = x - radius * 2.4f,
                        centerY = y,
                        size = radius * 1.5f,
                        color = noteColor,
                        strokeWidth = strokeWidth,
                    )
                }
                if (highlight) {
                    drawCircle(
                        color = accent.copy(alpha = 0.22f),
                        radius = radius * 2.1f,
                        center = Offset(x, y),
                    )
                }
            }
        }
    }
}

/** ارتفاع ثابت حامل. */
private val STAFF_HEIGHT = 108.dp

/** کلید سل تزئینی، کشیده با خط. */
private fun DrawScope.drawClef(
    startX: Float,
    topY: Float,
    bottomY: Float,
    color: Color,
    strokeWidth: Float,
) {
    val cx = startX + strokeWidth * 2.5f
    val cy = (topY + bottomY) / 2f
    val rx = strokeWidth * 1.9f
    val ry = (bottomY - topY) / 2.6f
    // یک بیضی و یک منحنی ساده — کافی برای اینکه «کلید سل» شناخته شود.
    drawOval(
        color = color,
        topLeft = Offset(cx - rx, cy - ry),
        size = androidx.compose.ui.geometry.Size(rx * 2, ry * 2),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeWidth * 0.7f),
    )
    drawLine(
        color = color,
        start = Offset(cx + rx * 0.4f, topY),
        end = Offset(cx + rx * 0.4f, bottomY),
        strokeWidth = strokeWidth * 0.7f,
    )
}

/** علامت دیز ساده. */
private fun DrawScope.drawSharp(
    x: Float,
    centerY: Float,
    size: Float,
    color: Color,
    strokeWidth: Float,
) {
    val half = size * 0.55f
    drawLine(
        color = color,
        start = Offset(x - size * 0.22f, centerY - half),
        end = Offset(x - size * 0.22f, centerY + half),
        strokeWidth = strokeWidth * 0.8f,
    )
    drawLine(
        color = color,
        start = Offset(x + size * 0.22f, centerY - half),
        end = Offset(x + size * 0.22f, centerY + half),
        strokeWidth = strokeWidth * 0.8f,
    )
    drawLine(
        color = color,
        start = Offset(x - half, centerY - size * 0.12f),
        end = Offset(x + half, centerY - size * 0.12f),
        strokeWidth = strokeWidth * 0.8f,
    )
    drawLine(
        color = color,
        start = Offset(x - half, centerY + size * 0.12f),
        end = Offset(x + half, centerY + size * 0.12f),
        strokeWidth = strokeWidth * 0.8f,
    )
}
