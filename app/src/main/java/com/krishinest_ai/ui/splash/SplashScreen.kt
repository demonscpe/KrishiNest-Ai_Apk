package com.krishinest_ai.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.data.Dest
import com.krishinest_ai.ui.components.KrishiNestLogo
import com.krishinest_ai.ui.components.KrishiNestMark
import com.krishinest_ai.ui.theme.EmeraldDeep
import com.krishinest_ai.ui.theme.EmeraldPrimary
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    resolveDestination: suspend () -> Dest,
    onDone: (Dest) -> Unit,
) {
    val grow = remember { Animatable(0f) }
    val scale = remember { Animatable(0.75f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { grow.animateTo(1f, tween(950, easing = FastOutSlowInEasing)) }
        launch { scale.animateTo(1f, tween(750, easing = FastOutSlowInEasing)) }
        launch {
            delay(350)
            textAlpha.animateTo(1f, tween(700))
        }
        val minDelay = async { delay(1_500) }
        val dest = resolveDestination()
        minDelay.await()
        onDone(dest)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(EmeraldPrimary, EmeraldDeep)),
            ),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KrishiNestMark(
                size = 132.dp,
                forceWhite = true,
                modifier = Modifier
                    .scale(scale.value * (0.86f + 0.14f * grow.value))
                    .alpha(grow.value),
            )
            Spacer(Modifier.height(22.dp))
            KrishiNestLogo(
                height = 64.dp,
                onEmerald = true,
                modifier = Modifier.alpha(textAlpha.value),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.splash_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(textAlpha.value),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ThreeDotLoader()
            Text(
                text = stringResource(R.string.splash_footer),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun ThreeDotLoader() {
    val transition = rememberInfiniteTransition(label = "splashDots")
    val dotPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dotPhase",
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0..2) {
            val active = dotPhase.toInt() % 3 == i
            Box(
                modifier = Modifier
                    .size(if (active) 9.dp else 7.dp)
                    .background(
                        color = Color.White.copy(alpha = if (active) 1f else 0.38f),
                        shape = CircleShape,
                    ),
            )
        }
    }
}
