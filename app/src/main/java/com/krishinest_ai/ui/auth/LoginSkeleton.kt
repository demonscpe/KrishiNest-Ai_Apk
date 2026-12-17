package com.krishinest_ai.ui.auth

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.krishinest_ai.ui.theme.Canvas
import com.krishinest_ai.ui.theme.Emerald800
import com.krishinest_ai.ui.theme.Emerald900

@Composable
private fun SkeletonBlock(
    modifier: Modifier = Modifier,
    alpha: Float,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp),
) {
    Box(
        modifier = modifier.background(
            brush = Brush.horizontalGradient(
                listOf(
                    Color(0xFFE6ECE8).copy(alpha = alpha * 0.7f),
                    Color.White.copy(alpha = alpha),
                    Color(0xFFE6ECE8).copy(alpha = alpha * 0.7f),
                ),
            ),
            shape = shape,
        ),
    )
}

@Composable
fun LoginSkeleton() {
    val transition = rememberInfiniteTransition(label = "loginSkeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(850), repeatMode = RepeatMode.Reverse),
        label = "skeletonAlpha",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Canvas)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(294.dp)
                .background(
                    Brush.linearGradient(listOf(Emerald900, Emerald800, Color(0xFF176B43))),
                    RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp),
                )
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 26.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            SkeletonBlock(Modifier.width(150.dp).height(18.dp), alpha)
            Spacer(Modifier.height(18.dp))
            SkeletonBlock(Modifier.width(210.dp).height(32.dp), alpha)
            Spacer(Modifier.height(10.dp))
            SkeletonBlock(Modifier.fillMaxWidth(0.78f).height(16.dp), alpha)
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SkeletonBlock(Modifier.width(190.dp).height(24.dp), alpha)
                    SkeletonBlock(Modifier.fillMaxWidth(0.8f).height(16.dp), alpha)
                    Spacer(Modifier.height(2.dp))
                    SkeletonBlock(
                        Modifier.fillMaxWidth().height(58.dp),
                        alpha,
                        RoundedCornerShape(14.dp),
                    )
                    SkeletonBlock(
                        Modifier.fillMaxWidth().height(58.dp),
                        alpha,
                        RoundedCornerShape(14.dp),
                    )
                    SkeletonBlock(
                        Modifier.fillMaxWidth().height(54.dp),
                        alpha,
                        RoundedCornerShape(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SkeletonBlock(
                Modifier.fillMaxWidth(0.65f).height(18.dp),
                alpha,
            )
        }
    }
}
