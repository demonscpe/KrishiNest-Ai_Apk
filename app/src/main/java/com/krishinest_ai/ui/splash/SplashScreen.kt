package com.krishinest_ai.ui.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.ui.components.InlineLoader
import com.krishinest_ai.ui.theme.Canvas
import com.krishinest_ai.ui.theme.Emerald100
import com.krishinest_ai.ui.theme.Emerald700
import com.krishinest_ai.ui.theme.Emerald800
import com.krishinest_ai.ui.theme.Emerald900
import com.krishinest_ai.ui.theme.InkSoft
import com.krishinest_ai.ui.theme.Leaf
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    val contentScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.88f,
        animationSpec = tween(800, easing = FastOutSlowInEasing),
        label = "contentScale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(900, delayMillis = 100),
        label = "contentAlpha",
    )

    LaunchedEffect(Unit) {
        started = true
        delay(2_200)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Canvas),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.78f)
                .background(
                    brush = Brush.verticalGradient(listOf(Emerald900, Emerald800, Emerald700)),
                    shape = RoundedCornerShape(bottomStart = 56.dp, bottomEnd = 56.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(176.dp)
                        .scale(contentScale)
                        .alpha(contentAlpha)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .background(Leaf, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(R.drawable.ic_splash_leaf),
                            contentDescription = null,
                            modifier = Modifier.size(74.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(26.dp))
                Text(
                    text = stringResource(R.string.brand_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = Color.White,
                    modifier = Modifier.alpha(contentAlpha),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.splash_tagline),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Emerald100,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(contentAlpha),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InlineLoader(color = Emerald800, modifier = Modifier.size(22.dp))
            Text(
                text = stringResource(R.string.splash_footer),
                style = MaterialTheme.typography.labelMedium,
                color = InkSoft,
                textAlign = TextAlign.Center,
            )
        }
    }
}
