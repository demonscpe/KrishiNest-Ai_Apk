package com.krishinest_ai.ui.splash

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.krishinest_ai.R
import com.krishinest_ai.data.Dest
import com.krishinest_ai.ui.components.SkeletonBox
import com.krishinest_ai.ui.components.rememberSkeletonAlpha

/**
 * Clean, logo-free startup loading screen that immediately resolves the session
 * and transitions directly to the next screen (Onboarding, Welcome, or Role Home).
 */
@Composable
fun SplashScreen(
    resolveDestination: suspend () -> Dest,
    onDone: (Dest) -> Unit,
) {
    LaunchedEffect(Unit) {
        onDone(resolveDestination())
    }

    val colors = MaterialTheme.colorScheme
    val alpha = rememberSkeletonAlpha("startupLoader")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Subtle skeleton preview matching the app layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBox(Modifier.width(120.dp).height(14.dp), alpha, RoundedCornerShape(6.dp))
                    SkeletonBox(Modifier.width(180.dp).height(22.dp), alpha, RoundedCornerShape(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBox(Modifier.size(36.dp), alpha, CircleShape)
                    SkeletonBox(Modifier.size(36.dp), alpha, CircleShape)
                }
            }

            SkeletonBox(Modifier.fillMaxWidth().height(132.dp), alpha, RoundedCornerShape(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SkeletonBox(Modifier.weight(1f).height(88.dp), alpha, RoundedCornerShape(16.dp))
                SkeletonBox(Modifier.weight(1f).height(88.dp), alpha, RoundedCornerShape(16.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SkeletonBox(Modifier.weight(1f).height(88.dp), alpha, RoundedCornerShape(16.dp))
                SkeletonBox(Modifier.weight(1f).height(88.dp), alpha, RoundedCornerShape(16.dp))
            }

            SkeletonBox(Modifier.fillMaxWidth().height(96.dp), alpha, RoundedCornerShape(16.dp))
            SkeletonBox(Modifier.fillMaxWidth().height(96.dp), alpha, RoundedCornerShape(16.dp))
        }

        // Clean centered loading indicator pill
        Surface(
            color = colors.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(18.dp),
            shadowElevation = 6.dp,
            modifier = Modifier.align(Alignment.Center),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = colors.primary,
                    strokeWidth = 2.5.dp,
                )
                Text(
                    text = stringResource(R.string.processing_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
            }
        }
        Spacer(Modifier.height(1.dp))
    }
}
