package com.krishinest_ai.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krishinest_ai.ui.theme.Leaf

@Composable
fun GrowLoader(modifier: Modifier = Modifier, size: Dp = 72.dp, color: Color = Leaf) {
    val transition = rememberInfiniteTransition(label = "grow")
    val grow by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "growValue",
    )
    val ring by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2_200, easing = LinearEasing)),
        label = "ring",
    )

    Canvas(modifier = modifier.size(size)) {
        val width = this.size.width
        val stroke = width * 0.07f

        rotate(ring) {
            drawArc(
                color = color.copy(alpha = 0.35f),
                startAngle = 0f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
                topLeft = Offset(stroke, stroke),
                size = Size(width - stroke * 2, width - stroke * 2),
            )
        }

        val baseX = width / 2f
        val baseY = width * 0.72f
        val stemTop = baseY - width * 0.34f * grow
        drawLine(
            color = color,
            start = Offset(baseX, baseY),
            end = Offset(baseX, stemTop),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )

        val leafSize = width * 0.20f * grow
        if (leafSize > 1f) {
            val leftLeaf = Path().apply {
                moveTo(baseX, stemTop + leafSize * 0.6f)
                quadraticTo(baseX - leafSize * 1.6f, stemTop - leafSize * 0.2f, baseX - leafSize * 1.2f, stemTop - leafSize * 1.1f)
                quadraticTo(baseX - leafSize * 0.1f, stemTop - leafSize * 0.7f, baseX, stemTop + leafSize * 0.6f)
            }
            val rightLeaf = Path().apply {
                moveTo(baseX, stemTop + leafSize * 0.6f)
                quadraticTo(baseX + leafSize * 1.6f, stemTop - leafSize * 0.2f, baseX + leafSize * 1.2f, stemTop - leafSize * 1.1f)
                quadraticTo(baseX + leafSize * 0.1f, stemTop - leafSize * 0.7f, baseX, stemTop + leafSize * 0.6f)
            }
            drawPath(leftLeaf, color)
            drawPath(rightLeaf, color)
        }
    }
}

@Composable
fun InlineLoader(color: Color, modifier: Modifier = Modifier) {
    CircularProgressIndicator(
        modifier = modifier.size(20.dp),
        color = color,
        strokeWidth = 2.5.dp,
    )
}
