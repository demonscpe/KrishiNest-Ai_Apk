package com.krishinest_ai.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Composable
fun rememberSkeletonAlpha(label: String = "appSkeleton"): Float {
    val transition = rememberInfiniteTransition(label = label)
    val alpha by transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "${label}_alpha",
    )
    return alpha
}

@Composable
fun SkeletonBox(
    modifier: Modifier,
    alpha: Float = rememberSkeletonAlpha(),
    shape: Shape = RoundedCornerShape(12.dp),
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha)),
    )
}

/**
 * Shimmer skeleton placeholder for Profile screen while fullProfile loads.
 */
@Composable
fun ProfileSkeletonLayout(modifier: Modifier = Modifier) {
    val alpha = rememberSkeletonAlpha("profileSkeleton")
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Profile Header Card Skeleton
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SkeletonBox(Modifier.size(68.dp), alpha, CircleShape)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    SkeletonBox(Modifier.fillMaxWidth(0.65f).height(20.dp), alpha, RoundedCornerShape(6.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.45f).height(14.dp), alpha, RoundedCornerShape(6.dp))
                    SkeletonBox(Modifier.fillMaxWidth(0.55f).height(14.dp), alpha, RoundedCornerShape(6.dp))
                }
            }
            SkeletonBox(Modifier.fillMaxWidth().height(46.dp), alpha, RoundedCornerShape(12.dp))
        }

        // Verification Card Skeleton
        SkeletonBox(Modifier.fillMaxWidth().height(175.dp), alpha, RoundedCornerShape(16.dp))

        // Nursery Details Card Skeleton
        SkeletonBox(Modifier.fillMaxWidth().height(190.dp), alpha, RoundedCornerShape(16.dp))

        // Photos Strip Skeleton
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(3) { SkeletonBox(Modifier.size(74.dp), alpha, RoundedCornerShape(12.dp)) }
        }
    }
}

/**
 * Shimmer skeleton placeholder for Batches, Spaces, Orders & Listings screens.
 */
@Composable
fun CardListSkeletonLayout(modifier: Modifier = Modifier) {
    val alpha = rememberSkeletonAlpha("listSkeleton")
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SkeletonBox(Modifier.fillMaxWidth().height(54.dp), alpha, RoundedCornerShape(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonBox(Modifier.width(76.dp).height(32.dp), alpha, RoundedCornerShape(99.dp))
            SkeletonBox(Modifier.width(92.dp).height(32.dp), alpha, RoundedCornerShape(99.dp))
            SkeletonBox(Modifier.width(84.dp).height(32.dp), alpha, RoundedCornerShape(99.dp))
        }
        repeat(4) {
            SkeletonBox(Modifier.fillMaxWidth().height(108.dp), alpha, RoundedCornerShape(16.dp))
        }
        Spacer(Modifier.height(8.dp))
    }
}
