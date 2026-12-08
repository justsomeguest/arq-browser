package dev.jsg.arq.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * The blank homepage's logo. It spins through one full 360°, pauses, then slowly eases back to 0°
 * as if balancing — and repeats. It is not a toy: no dragging, no throwing, and no tap handling of
 * its own (the page around it already turns a tap into search).
 */
@Composable
fun BoxScope.SpinningLogo() {
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            // One fast, full turn...
            rotation.animateTo(rotation.value + 360f, tween(1400, easing = LinearEasing))
            delay(700)
            // ...then a slow, careful return to 0°.
            rotation.animateTo(rotation.value - 360f, tween(6000, easing = FastOutSlowInEasing))
            delay(1400)
        }
    }

    Image(
        painterResource(dev.jsg.arq.R.drawable.ic_launcher_fg),
        "Arq",
        Modifier
            .align(Alignment.Center)
            .requiredSize(108.dp)
            .graphicsLayer { rotationZ = rotation.value },
    )
}
