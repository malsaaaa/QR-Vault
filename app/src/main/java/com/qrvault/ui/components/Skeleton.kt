package com.qrvault.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.qrvault.R
import com.qrvault.ui.theme.LocalReducedMotion
import com.qrvault.ui.theme.card

/** Placeholder shown while the collection loads. Pulses gently (static under reduced motion). */
@Composable
fun QrSkeletonGrid(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    count: Int = 6,
) {
    val reduced = LocalReducedMotion.current
    val alpha = if (reduced) {
        0.65f
    } else {
        val transition = rememberInfiniteTransition(label = "skeleton")
        val pulse by transition.animateFloat(
            initialValue = 0.4f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "skeletonAlpha",
        )
        pulse
    }
    val loading = stringResource(R.string.loading)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = loading },
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false,
    ) {
        items(List(count) { it }) { QrCardSkeleton(alpha = alpha) }
    }
}

@Composable
private fun QrCardSkeleton(alpha: Float) {
    val bone = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.card,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Spacer(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(bone, MaterialTheme.shapes.small),
            )
            Spacer(Modifier.height(12.dp))
            Spacer(
                Modifier
                    .fillMaxWidth(0.65f)
                    .height(14.dp)
                    .background(bone, MaterialTheme.shapes.extraSmall),
            )
            Spacer(Modifier.height(8.dp))
            Spacer(
                Modifier
                    .fillMaxWidth(0.4f)
                    .height(10.dp)
                    .background(bone, MaterialTheme.shapes.extraSmall),
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}
