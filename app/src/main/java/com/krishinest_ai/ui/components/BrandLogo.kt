package com.krishinest_ai.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R

/**
 * Full horizontal KrishiNest-AI logo lockup generated from assets/Logo.svg (150x45).
 * Automatically adapts colors for light, dark, and emerald-hero surfaces.
 */
@Composable
fun KrishiNestLogo(
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    onEmerald: Boolean = false,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val resId = when {
        onEmerald -> R.drawable.ic_krishinest_logo_white
        isDark -> R.drawable.ic_krishinest_logo_dark
        else -> R.drawable.ic_krishinest_logo
    }
    Image(
        painter = painterResource(resId),
        contentDescription = stringResource(R.string.brand_name),
        contentScale = ContentScale.Fit,
        modifier = modifier
            .height(height)
            .widthIn(max = 280.dp)
            .aspectRatio(150f / 45f),
    )
}

/**
 * Standalone circular leaf + AI sparkle emblem generated from assets/Splash.svg (108x108).
 */
@Composable
fun KrishiNestMark(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    forceWhite: Boolean = false,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val resId = when {
        forceWhite -> R.drawable.ic_krishinest_mark_white
        isDark -> R.drawable.ic_krishinest_mark_dark
        else -> R.drawable.ic_krishinest_mark
    }
    Image(
        painter = painterResource(resId),
        contentDescription = stringResource(R.string.brand_name),
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}
