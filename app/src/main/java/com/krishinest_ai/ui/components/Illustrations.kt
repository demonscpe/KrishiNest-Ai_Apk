package com.krishinest_ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krishinest_ai.ui.theme.AccentGreen
import com.krishinest_ai.ui.theme.Emerald600
import com.krishinest_ai.ui.theme.EmeraldPrimary
import com.krishinest_ai.ui.theme.MintContainer
import com.krishinest_ai.ui.theme.MintLight
import com.krishinest_ai.ui.theme.Sun

/**
 * Animated white sprout growing from a seed, used on the splash screen.
 */
@Composable
fun AnimatedSproutIcon(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    color: Color = Color.White,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val seedY = h * 0.78f

        // Seed base
        val seedScale = (clamped * 2f).coerceAtMost(1f)
        drawOval(
            color = color.copy(alpha = 0.95f),
            topLeft = Offset(cx - w * 0.14f * seedScale, seedY - h * 0.07f * seedScale),
            size = Size(w * 0.28f * seedScale, h * 0.14f * seedScale),
        )

        // Subtle ground line
        drawLine(
            color = color.copy(alpha = 0.35f),
            start = Offset(cx - w * 0.24f * seedScale, seedY + h * 0.07f),
            end = Offset(cx + w * 0.24f * seedScale, seedY + h * 0.07f),
            strokeWidth = w * 0.035f,
            cap = StrokeCap.Round,
        )

        // Growing stem
        val stemProgress = ((clamped - 0.15f) / 0.55f).coerceIn(0f, 1f)
        val stemTop = seedY - h * 0.38f * stemProgress
        if (stemProgress > 0f) {
            drawLine(
                color = color,
                start = Offset(cx, seedY - h * 0.02f),
                end = Offset(cx, stemTop),
                strokeWidth = w * 0.055f,
                cap = StrokeCap.Round,
            )
        }

        // Unfurling leaves
        val leafProgress = ((clamped - 0.40f) / 0.60f).coerceIn(0f, 1f)
        if (leafProgress > 0f) {
            val lw = w * 0.28f * leafProgress
            val lh = h * 0.24f * leafProgress
            val leftLeaf = Path().apply {
                moveTo(cx, stemTop + lh * 0.42f)
                cubicTo(cx - lw * 0.75f, stemTop + lh * 0.3f, cx - lw * 1.15f, stemTop - lh * 0.4f, cx - lw * 0.9f, stemTop - lh * 0.95f)
                cubicTo(cx - lw * 0.25f, stemTop - lh * 0.9f, cx - lw * 0.05f, stemTop - lh * 0.2f, cx, stemTop + lh * 0.42f)
            }
            val rightLeaf = Path().apply {
                moveTo(cx, stemTop + lh * 0.2f)
                cubicTo(cx + lw * 0.78f, stemTop + lh * 0.08f, cx + lw * 1.18f, stemTop - lh * 0.58f, cx + lw * 0.92f, stemTop - lh * 1.12f)
                cubicTo(cx + lw * 0.28f, stemTop - lh * 1.05f, cx + lw * 0.06f, stemTop - lh * 0.36f, cx, stemTop + lh * 0.2f)
            }
            drawPath(leftLeaf, color)
            drawPath(rightLeaf, color.copy(alpha = 0.92f))
        }
    }
}

/**
 * Slide 1: Flat leafy illustration of healthy seedlings in a tray with a verified badge.
 */
@Composable
fun FarmerSeedlingsIllustration(modifier: Modifier = Modifier, size: Dp = 230.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Soft mint backdrop circle
        drawCircle(MintLight, radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.48f))
        drawCircle(MintContainer, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.48f))

        // Sun
        drawCircle(Sun.copy(alpha = 0.9f), radius = w * 0.075f, center = Offset(w * 0.72f, h * 0.24f))

        // Seedling tray
        drawRoundRect(
            color = EmeraldPrimary,
            topLeft = Offset(w * 0.16f, h * 0.64f),
            size = Size(w * 0.68f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        )
        drawRoundRect(
            color = Color(0xFF146B43),
            topLeft = Offset(w * 0.19f, h * 0.67f),
            size = Size(w * 0.62f, h * 0.04f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
        )

        // 3 healthy sprouts
        listOf(0.32f, 0.50f, 0.68f).forEachIndexed { idx, xFrac ->
            val sx = w * xFrac
            val heightFactor = if (idx == 1) 0.28f else 0.22f
            val sy = h * 0.64f
            val top = sy - h * heightFactor
            drawLine(Emerald600, Offset(sx, sy), Offset(sx, top), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
            val lLeaf = Path().apply {
                moveTo(sx, top + h * 0.06f)
                quadraticTo(sx - w * 0.09f, top + h * 0.02f, sx - w * 0.07f, top - h * 0.05f)
                quadraticTo(sx - w * 0.01f, top - h * 0.02f, sx, top + h * 0.06f)
            }
            val rLeaf = Path().apply {
                moveTo(sx, top + h * 0.03f)
                quadraticTo(sx + w * 0.09f, top - h * 0.01f, sx + w * 0.07f, top - h * 0.08f)
                quadraticTo(sx + w * 0.01f, top - h * 0.05f, sx, top + h * 0.03f)
            }
            drawPath(lLeaf, AccentGreen)
            drawPath(rLeaf, Emerald600)
        }

        // Verified check badge
        val bx = w * 0.72f
        val by = h * 0.44f
        drawCircle(Color.White, radius = w * 0.10f, center = Offset(bx, by))
        drawCircle(EmeraldPrimary, radius = w * 0.085f, center = Offset(bx, by))
        val check = Path().apply {
            moveTo(bx - w * 0.038f, by)
            lineTo(bx - w * 0.008f, by + w * 0.032f)
            lineTo(bx + w * 0.042f, by - w * 0.028f)
        }
        drawPath(check, Color.White, style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))
    }
}

/**
 * Slide 2: Flat leafy illustration of a greenhouse / nursery dashboard.
 */
@Composable
fun NurseryManageIllustration(modifier: Modifier = Modifier, size: Dp = 230.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(MintLight, radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.50f))

        // Greenhouse arch
        val roof = Path().apply {
            moveTo(w * 0.18f, h * 0.52f)
            quadraticTo(w * 0.50f, h * 0.14f, w * 0.82f, h * 0.52f)
            lineTo(w * 0.82f, h * 0.76f)
            lineTo(w * 0.18f, h * 0.76f)
            close()
        }
        drawPath(roof, MintContainer)
        drawPath(roof, EmeraldPrimary, style = Stroke(width = w * 0.025f, cap = StrokeCap.Round))

        // Inner shelves (batches)
        for (row in 0..1) {
            val y = h * (0.50f + row * 0.13f)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 0.25f, y),
                size = Size(w * 0.50f, h * 0.085f),
                cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
            )
            for (col in 0..3) {
                val tx = w * (0.30f + col * 0.12f)
                drawCircle(
                    color = if ((row + col) % 2 == 0) AccentGreen else Emerald600,
                    radius = w * 0.032f,
                    center = Offset(tx, y + h * 0.042f),
                )
            }
        }

        // Leaf accent floating top-left
        val leaf = Path().apply {
            moveTo(w * 0.20f, h * 0.34f)
            cubicTo(w * 0.14f, h * 0.24f, w * 0.22f, h * 0.14f, w * 0.30f, h * 0.16f)
            cubicTo(w * 0.31f, h * 0.25f, w * 0.26f, h * 0.33f, w * 0.20f, h * 0.34f)
        }
        drawPath(leaf, AccentGreen)
    }
}

/**
 * Slide 3: Flat leafy illustration of QR tray traceability.
 */
@Composable
fun QrTraceIllustration(modifier: Modifier = Modifier, size: Dp = 230.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(MintLight, radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.50f))

        // QR card
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.27f, h * 0.24f),
            size = Size(w * 0.46f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )
        drawRoundRect(
            color = EmeraldPrimary,
            topLeft = Offset(w * 0.27f, h * 0.24f),
            size = Size(w * 0.46f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = Stroke(width = w * 0.02f),
        )

        // Stylized QR blocks
        val qrSize = w * 0.30f
        val qx = w * 0.35f
        val qy = h * 0.31f
        val cell = qrSize / 5f
        val filled = listOf(
            0 to 0, 1 to 0, 3 to 0, 4 to 0,
            0 to 1, 2 to 1, 4 to 1,
            1 to 2, 2 to 2, 3 to 2,
            0 to 3, 2 to 3, 4 to 3,
            0 to 4, 1 to 4, 3 to 4, 4 to 4,
        )
        filled.forEach { (c, r) ->
            drawRoundRect(
                color = if ((c + r) % 3 == 0) EmeraldPrimary else Emerald600,
                topLeft = Offset(qx + c * cell + 2f, qy + r * cell + 2f),
                size = Size(cell - 4f, cell - 4f),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }

        // Scan laser line
        drawLine(
            color = AccentGreen,
            start = Offset(w * 0.22f, h * 0.48f),
            end = Offset(w * 0.78f, h * 0.48f),
            strokeWidth = w * 0.022f,
            cap = StrokeCap.Round,
        )

        // Bottom info bars inside card
        drawRoundRect(MintContainer, Offset(w * 0.34f, h * 0.64f), Size(w * 0.32f, h * 0.028f), CornerRadius(6f, 6f))
        drawRoundRect(AccentGreen.copy(alpha = 0.6f), Offset(w * 0.38f, h * 0.69f), Size(w * 0.24f, h * 0.024f), CornerRadius(6f, 6f))
    }
}

/**
 * Welcome screen flat leafy hero emblem.
 */
@Composable
fun WelcomeHeroIllustration(modifier: Modifier = Modifier, size: Dp = 210.dp) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(MintLight, radius = w * 0.45f, center = Offset(w * 0.5f, h * 0.5f))
        drawCircle(MintContainer, radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.5f))
        drawCircle(EmeraldPrimary, radius = w * 0.24f, center = Offset(w * 0.5f, h * 0.5f))

        // White sprout inside
        val cx = w * 0.5f
        val base = h * 0.62f
        drawLine(Color.White, Offset(cx, base), Offset(cx, h * 0.40f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
        val left = Path().apply {
            moveTo(cx, h * 0.48f)
            cubicTo(cx - w * 0.14f, h * 0.46f, cx - w * 0.16f, h * 0.34f, cx - w * 0.11f, h * 0.30f)
            cubicTo(cx - w * 0.03f, h * 0.31f, cx, h * 0.39f, cx, h * 0.48f)
        }
        val right = Path().apply {
            moveTo(cx, h * 0.44f)
            cubicTo(cx + w * 0.14f, h * 0.42f, cx + w * 0.16f, h * 0.30f, cx + w * 0.11f, h * 0.26f)
            cubicTo(cx + w * 0.03f, h * 0.27f, cx, h * 0.35f, cx, h * 0.44f)
        }
        drawPath(left, Color.White)
        drawPath(right, AccentGreen)

        // Orbiting small accents
        drawCircle(Sun, radius = w * 0.045f, center = Offset(w * 0.78f, h * 0.25f))
        drawCircle(AccentGreen, radius = w * 0.035f, center = Offset(w * 0.21f, h * 0.33f))
    }
}
